package org.example.service;

import org.example.dto.NodeCoverage;
import org.example.dto.RoadmapGraph;
import org.example.dto.RoadmapPath;
import org.example.dto.RoadmapProgress;
import org.example.entity.*;
import org.example.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Monta e mantem o plano de estudo diario. O plano e persistido (um por dia/trilha)
 * e as tarefas tem progresso mensuravel a partir de leitura, questoes, exercicios,
 * revisao de flashcards e conclusao do no.
 */
@Service
public class StudyPlanService {

    private static final Logger log = LoggerFactory.getLogger(StudyPlanService.class);

    private final RoadmapService roadmapService;
    private final StudyGoalService goalService;
    private final StudySessionRepository sessionRepository;
    private final SummaryService summaryService;
    private final QuestionRepository questionRepository;
    private final QuestionAttemptRepository attemptRepository;
    private final FlashcardRepository flashcardRepository;
    private final ExerciseRepository exerciseRepository;
    private final RoadmapNodeRepository nodeRepository;
    private final StudyPlanRepository planRepository;
    private final StudyPlanTaskRepository taskRepository;
    private final ReadingProgressRepository readingProgressRepository;
    private final ExerciseCompletionRepository exerciseCompletionRepository;
    private final ContentCoverageService coverageService;
    /** Filtro de itens reais do no (Etapa M1); ausente em testes unitarios com mocks. */
    private NodeContentCatalogService catalogService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCatalogService(NodeContentCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @org.springframework.beans.factory.annotation.Value("${studynotify.study-plan.min-quiz-score:70}")
    private int minQuizScore = 70;

    /** Numero maximo de exercicios do no incluidos no pacote do dia. */
    @org.springframework.beans.factory.annotation.Value("${studynotify.study-plan.daily-exercise-cap:2}")
    private int dailyExerciseCap = 2;

    public StudyPlanService(RoadmapService roadmapService,
                            StudyGoalService goalService,
                            StudySessionRepository sessionRepository,
                            SummaryService summaryService,
                            QuestionRepository questionRepository,
                            QuestionAttemptRepository attemptRepository,
                            FlashcardRepository flashcardRepository,
                            ExerciseRepository exerciseRepository,
                            RoadmapNodeRepository nodeRepository,
                            StudyPlanRepository planRepository,
                            StudyPlanTaskRepository taskRepository,
                            ReadingProgressRepository readingProgressRepository,
                            ExerciseCompletionRepository exerciseCompletionRepository,
                            ContentCoverageService coverageService) {
        this.coverageService = coverageService;
        this.roadmapService = roadmapService;
        this.goalService = goalService;
        this.sessionRepository = sessionRepository;
        this.summaryService = summaryService;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.flashcardRepository = flashcardRepository;
        this.exerciseRepository = exerciseRepository;
        this.nodeRepository = nodeRepository;
        this.planRepository = planRepository;
        this.taskRepository = taskRepository;
        this.readingProgressRepository = readingProgressRepository;
        this.exerciseCompletionRepository = exerciseCompletionRepository;
    }

    /** Sincronizado: evita que duas requisicoes simultaneas criem tarefas duplicadas no mesmo plano. */
    public synchronized Map<String, Object> today(String slug) {
        try {
            StudyGoal goal = goalService.get();
            String effectiveSlug = (slug == null || slug.isBlank()) ? goal.getRoadmapSlug() : slug.trim();
            if (effectiveSlug == null || effectiveSlug.isBlank()) effectiveSlug = "backend";

            LocalDate date = LocalDate.now();
            String finalSlug = effectiveSlug;
            StudyPlan plan = planRepository.findFirstByPlanDateAndRoadmapSlugOrderByIdDesc(date, effectiveSlug)
                    .orElse(null);
            if (plan == null) {
                try {
                    StudyPlan p = new StudyPlan();
                    p.setPlanDate(date);
                    p.setRoadmapSlug(finalSlug);
                    p.setGoalId(goal.getId());
                    p.setStatus("PLANNED");
                    plan = planRepository.save(p);
                } catch (Exception e) {
                    plan = planRepository.findFirstByPlanDateAndRoadmapSlugOrderByIdDesc(date, effectiveSlug)
                            .orElse(null);
                    if (plan == null) throw e;
                }
            }

            if (!"FINISHED".equals(plan.getStatus())) {
                RoadmapNode resolved = resolvePlanNode(plan, effectiveSlug);
                if (resolved != null && !Objects.equals(plan.getNodeId(), resolved.getId())) {
                    try {
                        plan.setNodeId(resolved.getId());
                        plan = planRepository.save(plan);
                    } catch (Exception e) {
                        log.warn("Falha ao atualizar nodeId do plano {}: {}", plan.getId(), e.getMessage());
                    }
                }
            }

            RoadmapNode node = plan.getNodeId() == null ? null : nodeRepository.findById(plan.getNodeId()).orElse(null);
            try {
                ensureTasks(plan, node, goal);
            } catch (Exception e) {
                log.warn("Falha ao criar tarefas do plano {}: {}", plan.getId(), e.getMessage(), e);
            }
            try {
                node = refreshPlan(plan);
            } catch (Exception e) {
                log.warn("Falha ao atualizar progresso do plano {}: {}", plan.getId(), e.getMessage(), e);
            }
            if (!"FINISHED".equals(plan.getStatus())) {
                node = advanceNodeIfDone(plan, node, goal, false);
            }

            return buildPayload(plan, node, goal, effectiveSlug);
        } catch (Exception e) {
            String safeSlug = (slug == null || slug.isBlank()) ? "backend" : slug.trim();
            log.error("Falha ao gerar plano do dia (slug={}): {}", safeSlug, e.getMessage(), e);
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("roadmapSlug", safeSlug);
            fallback.put("goal", goalToMapSafe());
            fallback.put("plan", Map.of("status", "PLANNED", "percent", 0.0, "doneTasks", 0, "totalTasks", 0));
            fallback.put("tasks", List.of());
            fallback.put("planProgress", Map.of("done", 0, "target", 0, "percent", 0.0));
            fallback.put("progress", null);
            fallback.put("nextNode", null);
            fallback.put("summary", Map.of("id", "", "title", "Sem conteudo", "content", "Nao foi possivel gerar o plano agora.", "sourceUrl", "", "docsUrl", "", "topicId", "", "currentPage", 0, "totalPages", 0));
            fallback.put("questions", List.of());
            fallback.put("flashcards", List.of());
            fallback.put("exercises", List.of());
            fallback.put("stats", Map.of("streakDays", 0, "focusMinutesToday", 0, "focusMinutesWeek", 0, "focusMinutesTotal", 0));
            fallback.put("error", e.getClass().getSimpleName() + ": " + String.valueOf(e.getMessage()));
            return fallback;
        }
    }

    private Map<String, Object> goalToMapSafe() {
        try {
            return goalToMap(goalService.get());
        } catch (Exception e) {
            return Map.of("roadmapSlug", "backend", "dailyMinutes", 60, "weeklyHours", 5, "weeklyNodes", 5,
                    "dailyPages", 6, "dailyQuestions", 10, "dailyExercises", 1);
        }
    }

    public List<Map<String, Object>> roadmapOptions() {
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            for (Roadmap r : nullSafe(roadmapService.findAll())) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("slug", r.getSlug());
                m.put("title", r.getTitle());
                result.add(m);
            }
        } catch (Exception e) {
            log.warn("Falha ao listar roadmaps para o plano do dia: {}", e.getMessage());
        }
        if (result.isEmpty()) {
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("slug", "backend");
            fallback.put("title", "Backend");
            result.add(fallback);
        }
        return result;
    }

    public Map<String, Object> refresh(Long planId) {
        StudyPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("StudyPlan not found: " + planId));
        StudyGoal goal = goalService.get();
        RoadmapNode node;
        try {
            node = refreshPlan(plan);
        } catch (Exception e) {
            log.warn("Falha ao atualizar plano {}: {}", planId, e.getMessage(), e);
            node = plan.getNodeId() == null ? null : nodeRepository.findById(plan.getNodeId()).orElse(null);
        }
        if (!"FINISHED".equals(plan.getStatus())) {
            node = advanceNodeIfDone(plan, node, goal, false);
        }
        return buildPayload(plan, node, goal, plan.getRoadmapSlug());
    }

    @Transactional
    public int refreshToday() {
        try {
            List<StudyPlan> plans = planRepository.findByPlanDate(LocalDate.now());
            int refreshed = 0;
            StudyGoal goal = goalService.get();
            for (StudyPlan plan : plans) {
                try {
                    RoadmapNode node = refreshPlan(plan);
                    if (!"FINISHED".equals(plan.getStatus())) {
                        advanceNodeIfDone(plan, node, goal, false);
                    }
                    refreshed++;
                } catch (Exception e) {
                    log.warn("Falha ao atualizar plano do dia {} (id={}): {}", plan.getRoadmapSlug(), plan.getId(), e.getMessage(), e);
                }
            }
            return refreshed;
        } catch (Exception e) {
            log.warn("Falha ao listar planos do dia para refresh: {}", e.getMessage(), e);
            return 0;
        }
    }

    /** Encerra o dia no ponto atual, sem concluir o proximo no (Etapa L2). */
    @Transactional
    public synchronized Map<String, Object> finishDay(String slug) {
        StudyPlan plan = findTodayPlan(slug);
        if ("FINISHED".equals(plan.getStatus())) {
            return buildPayload(plan, currentNode(plan), goalService.get(), effectiveSlug(slug));
        }
        refreshPlan(plan);
        plan.setStatus("FINISHED");
        plan.setUpdatedAt(LocalDateTime.now());
        plan = planRepository.save(plan);
        return buildPayload(plan, currentNode(plan), goalService.get(), effectiveSlug(slug));
    }

    /** Continua no proximo no elegivel mesmo que a meta diaria ja tenha sido atingida. */
    @Transactional
    public synchronized Map<String, Object> continueDay(String slug) {
        StudyPlan plan = findTodayPlan(slug);
        String targetSlug = effectiveSlug(slug);
        Long nextId = nextReadyNodeId(targetSlug);
        if (nextId == null) {
            throw new IllegalArgumentException("Trilha concluida ou sem nos prontos: nao ha proximo no disponivel.");
        }
        StudyGoal goal = goalService.get();
        return selectNodeInternal(plan, nextId, goal, targetSlug);
    }

    /** Seleciona um no elegivel do roadmap para o plano do dia (validado em L2). */
    @Transactional
    public synchronized Map<String, Object> selectNode(String slug, Long nodeId) {
        if (nodeId == null) throw new IllegalArgumentException("nodeId e obrigatorio");
        StudyPlan plan = findTodayPlan(slug);
        return selectNodeInternal(plan, nodeId, goalService.get(), effectiveSlug(slug));
    }

    private Map<String, Object> selectNodeInternal(StudyPlan plan, Long nodeId, StudyGoal goal,
                                                   String targetSlug) {
        RoadmapNode node = nodeRepository.findById(nodeId)
                .orElseThrow(() -> new IllegalArgumentException("RoadmapNode not found: " + nodeId));
        if (node.getRoadmap() == null || !targetSlug.equalsIgnoreCase(node.getRoadmap().getSlug())) {
            throw new IllegalArgumentException("O no nao pertence a trilha selecionada.");
        }
        if (RoadmapService.STATUS_DONE.equals(node.getStatus())) {
            throw new IllegalArgumentException("Este no ja foi concluido.");
        }
        if (node.getPrerequisite() != null && !RoadmapService.STATUS_DONE.equals(node.getPrerequisite().getStatus())) {
            throw new IllegalArgumentException("Pre-requisito ainda nao concluido: " + node.getPrerequisite().getTitle());
        }
        // Nos em preparacao podem ser abertos para inspecao/curadoria, mas a conclusao
        // permanece bloqueada pelo gate de conteudo real (Etapa L1).
        plan.setNodeId(node.getId());
        plan.setStatus("ACTIVE");
        plan.setUpdatedAt(LocalDateTime.now());
        plan = planRepository.save(plan);
        ensureTasks(plan, node, goal);
        node = refreshPlan(plan);
        return buildPayload(plan, node, goal, targetSlug);
    }

    private StudyPlan findTodayPlan(String slug) {
        String targetSlug = effectiveSlug(slug);
        StudyPlan plan = planRepository.findFirstByPlanDateAndRoadmapSlugOrderByIdDesc(LocalDate.now(), targetSlug)
                .orElseThrow(() -> new IllegalArgumentException("Plano do dia nao encontrado para " + targetSlug));
        return plan;
    }

    private String effectiveSlug(String slug) {
        String effective = (slug == null || slug.isBlank()) ? goalService.get().getRoadmapSlug() : slug.trim();
        return (effective == null || effective.isBlank()) ? "backend" : effective;
    }

    private RoadmapNode currentNode(StudyPlan plan) {
        return plan.getNodeId() == null ? null : nodeRepository.findById(plan.getNodeId()).orElse(null);
    }

    @Transactional
    public Map<String, Object> adjustTaskProgress(Long taskId, int delta) {
        StudyPlanTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("StudyPlanTask not found: " + taskId));
        int target = Math.max(0, task.getTargetCount());
        int next = Math.max(0, Math.min(target, task.getProgressCount() + delta));
        task.setProgressCount(next);
        task.setStatus(statusFor(next, target));
        taskRepository.save(task);
        StudyPlan plan = task.getPlan();
        try {
            // Usa o mesmo recalculo do refresh para nao burlar o gate de acerto do quiz.
            RoadmapNode node = refreshPlan(plan);
            if (!"FINISHED".equals(plan.getStatus())) {
                advanceNodeIfDone(plan, node, goalService.get(), false);
            }
        } catch (Exception e) {
            log.warn("Falha ao recalcular status do plano {} apos ajuste da tarefa {}: {}", plan.getId(), taskId, e.getMessage(), e);
        }
        return taskToMap(taskRepository.findById(taskId).orElse(task));
    }

    // ---------------- criacao de tarefas ----------------

    private List<StudyPlanTask> tasksForNode(List<StudyPlanTask> all, StudyPlan plan) {
        Long current = plan.getNodeId();
        List<StudyPlanTask> result = new ArrayList<>();
        for (StudyPlanTask t : all) {
            Long nodeId = t.getNodeId();
            if (nodeId == null || Objects.equals(nodeId, current) || current == null) {
                result.add(t);
            }
        }
        return result;
    }

    private void ensureTasks(StudyPlan plan, RoadmapNode node, StudyGoal goal) {
        List<StudyPlanTask> all = taskRepository.findByPlan_IdOrderByOrderIndexAscIdAsc(plan.getId());
        List<StudyPlanTask> existing = tasksForNode(all, plan);
        Set<String> present = new HashSet<>();
        for (StudyPlanTask t : existing) {
            if (t.getType() != null) present.add(t.getType());
        }
        if (present.containsAll(List.of(
                StudyPlanTask.TYPE_READ_CONTENT,
                StudyPlanTask.TYPE_ANSWER_QUESTIONS,
                StudyPlanTask.TYPE_DO_EXERCISE,
                StudyPlanTask.TYPE_REVIEW_FLASHCARDS,
                StudyPlanTask.TYPE_COMPLETE_NODE))) {
            upgradeExistingTasks(existing);
            return;
        }

        Summary summary = resolveSummary(node);
        Long summaryId = summary == null ? null : safeId(summary::getId);
        Long topicId = topicIdOf(node, summary);
        Long nodeId = node == null ? null : node.getId();
        int order = all.stream().mapToInt(StudyPlanTask::getOrderIndex).max().orElse(-1) + 1;

        if (!present.contains(StudyPlanTask.TYPE_READ_CONTENT)) {
            StudyPlanTask read = newTask(plan, StudyPlanTask.TYPE_READ_CONTENT, order++, goal.getDailyPages(), topicId, nodeId);
            read.setSummaryId(summaryId);
            saveTask(read);
        }
        if (!present.contains(StudyPlanTask.TYPE_ANSWER_QUESTIONS)) {
            int availableQuestions = topicId == null ? 0 : realQuestions(topicId).size();
            StudyPlanTask questions = newTask(plan, StudyPlanTask.TYPE_ANSWER_QUESTIONS, order++,
                    Math.min(goal.getDailyQuestions(), availableQuestions), topicId, nodeId);
            questions.setMinScore(minQuizScore);
            saveTask(questions);
        }
        if (!present.contains(StudyPlanTask.TYPE_DO_EXERCISE)) {
            List<Exercise> exercises = topicId == null ? List.of() : realExercises(topicId);
            int exerciseTarget = Math.min(Math.min(goal.getDailyExercises(), dailyExerciseCap), exercises.size());
            StudyPlanTask exercise = newTask(plan, StudyPlanTask.TYPE_DO_EXERCISE, order++, exerciseTarget, topicId, nodeId);
            exercise.setExerciseId(exercises.isEmpty() ? null : exercises.get(0).getId());
            saveTask(exercise);
        }
        if (!present.contains(StudyPlanTask.TYPE_REVIEW_FLASHCARDS)) {
            long due = 0;
            try {
                if (topicId != null) {
                    Set<Long> realIds = new HashSet<>(realFlashcardIds(topicId));
                    due = flashcardRepository.findDueByTopic(LocalDate.now(), topicId).stream()
                            .filter(f -> realIds.contains(f.getId())).count();
                }
            } catch (Exception e) { log.warn("Falha ao contar flashcards devidos (topicId={}): {}", topicId, e.getMessage()); }
            StudyPlanTask flashcards = newTask(plan, StudyPlanTask.TYPE_REVIEW_FLASHCARDS, order++,
                    (int) Math.min(3, due), topicId, nodeId);
            saveTask(flashcards);
        }
        if (!present.contains(StudyPlanTask.TYPE_COMPLETE_NODE)) {
            saveTask(newTask(plan, StudyPlanTask.TYPE_COMPLETE_NODE, order, 1, topicId, nodeId));
        }
    }

    /** Planos criados antes da Etapa K nao tinham minScore; aplica o default sem zerar progresso. */
    private void upgradeExistingTasks(List<StudyPlanTask> tasks) {
        for (StudyPlanTask task : tasks) {
            if (StudyPlanTask.TYPE_ANSWER_QUESTIONS.equals(task.getType()) && task.getMinScore() <= 0) {
                task.setMinScore(minQuizScore);
                taskRepository.save(task);
            }
        }
    }

    /** Target zero permanece PENDING: conteudo ausente nao pode virar tarefa concluida (L1). */
    private void saveTask(StudyPlanTask task) {
        task.setProgressCount(0);
        task.setStatus(StudyPlanTask.STATUS_PENDING);
        taskRepository.save(task);
    }

    private StudyPlanTask newTask(StudyPlan plan, String type, int order, int target, Long topicId, Long nodeId) {
        StudyPlanTask task = new StudyPlanTask();
        task.setPlan(plan);
        task.setType(type);
        task.setTargetCount(Math.max(0, target));
        task.setProgressCount(0);
        task.setStatus(StudyPlanTask.STATUS_PENDING);
        task.setTopicId(topicId);
        task.setNodeId(nodeId);
        task.setOrderIndex(order);
        return task;
    }

    // ---------------- progresso ----------------

    private RoadmapNode refreshPlan(StudyPlan plan) {
        List<StudyPlanTask> allTasks = taskRepository.findByPlan_IdOrderByOrderIndexAscIdAsc(plan.getId());
        List<StudyPlanTask> tasks = tasksForNode(allTasks, plan);
        RoadmapNode node = plan.getNodeId() == null ? null : nodeRepository.findById(plan.getNodeId()).orElse(null);
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        boolean contentReady = isContentReady(node);

        for (StudyPlanTask task : tasks) {
            try {
                int source = sourceProgress(task, node, todayStart);
                int target = Math.max(0, task.getTargetCount());
                int progress = Math.max(0, Math.min(Math.max(source, task.getProgressCount()), target));
                if (target <= 0) {
                    progress = 0;
                }
                task.setProgressCount(progress);
                // 0 flashcards devidos com conteudo pronto nao bloqueia o no (criterio K2).
                if (target <= 0 && StudyPlanTask.TYPE_REVIEW_FLASHCARDS.equals(task.getType()) && contentReady) {
                    task.setStatus(StudyPlanTask.STATUS_DONE);
                } else {
                    task.setStatus(statusFor(progress, target));
                }
                taskRepository.save(task);
            } catch (Exception e) {
                log.warn("Falha ao calcular progresso da tarefa {} (plan={}): {}", task.getId(), plan.getId(), e.getMessage());
            }
        }

        // A tarefa COMPLETE_NODE nao pode bloquear a propria conclusao do no:
        // quando todas as demais tarefas estao DONE, o no e concluido (idempotente).
        boolean othersDone = tasks.stream()
                .filter(t -> !StudyPlanTask.TYPE_COMPLETE_NODE.equals(t.getType()))
                .allMatch(t -> StudyPlanTask.STATUS_DONE.equals(t.getStatus()));
        boolean hasContentTasks = tasks.stream()
                .anyMatch(t -> !StudyPlanTask.TYPE_COMPLETE_NODE.equals(t.getType()) && t.getTargetCount() > 0);
        boolean quizMet = tasks.stream()
                .filter(t -> StudyPlanTask.TYPE_ANSWER_QUESTIONS.equals(t.getType()))
                .allMatch(t -> quizAccuracyMet(t, todayStart));
        if (!tasks.isEmpty() && node != null && contentReady && ((othersDone && hasContentTasks && quizMet)
                || RoadmapService.STATUS_DONE.equals(node.getStatus()))) {
            try {
                if (!RoadmapService.STATUS_DONE.equals(node.getStatus())) {
                    node.setStatus(RoadmapService.STATUS_DONE);
                    node.setCompletedAt(LocalDateTime.now());
                    nodeRepository.save(node);
                }
                for (StudyPlanTask task : tasks) {
                    if (StudyPlanTask.TYPE_COMPLETE_NODE.equals(task.getType())) {
                        task.setProgressCount(Math.max(1, task.getTargetCount()));
                        task.setStatus(StudyPlanTask.STATUS_DONE);
                        taskRepository.save(task);
                    }
                }
            } catch (Exception e) {
                log.warn("Falha ao concluir no/plano {}: {}", plan.getId(), e.getMessage(), e);
            }
        }

        updatePlanStatus(plan, tasks, node, contentReady);
        return node;
    }

    private boolean isContentReady(RoadmapNode node) {
        if (node == null || coverageService == null) return false;
        try {
            return coverageService.coverageOf(node).isReady();
        } catch (Exception e) {
            log.warn("Falha ao avaliar prontidao de conteudo do no {}: {}", node.getId(), e.getMessage());
            return false;
        }
    }

    /** Avanca o plano do dia ao proximo no elegivel quando o no atual foi concluido (L2). */
    private RoadmapNode advanceNodeIfDone(StudyPlan plan, RoadmapNode node, StudyGoal goal, boolean force) {
        if (node == null || !RoadmapService.STATUS_DONE.equals(node.getStatus())) return node;
        if (!force && dailyGoalMet(goal)) {
            if (!"DONE".equals(plan.getStatus())) {
                plan.setStatus("DONE");
                plan.setUpdatedAt(LocalDateTime.now());
                planRepository.save(plan);
            }
            return node;
        }
        Long nextId = nextReadyNodeId(plan.getRoadmapSlug());
        if (nextId == null) {
            if (!"DONE".equals(plan.getStatus())) {
                plan.setStatus("DONE");
                plan.setUpdatedAt(LocalDateTime.now());
                planRepository.save(plan);
            }
            return node;
        }
        RoadmapNode next = nodeRepository.findById(nextId).orElse(null);
        if (next == null || RoadmapService.STATUS_DONE.equals(next.getStatus())) return node;
        plan.setNodeId(next.getId());
        plan.setStatus("ACTIVE");
        plan.setUpdatedAt(LocalDateTime.now());
        plan = planRepository.save(plan);
        ensureTasks(plan, next, goal);
        return refreshPlan(plan);
    }

    /** Proximo no elegivel com conteudo real, conforme o caminho visual da trilha. */
    private Long nextReadyNodeId(String slug) {
        try {
            RoadmapPath path = roadmapService.path(slug, null);
            if (path != null) return path.nextNodeId();
        } catch (Exception e) {
            log.warn("Falha ao calcular o proximo no pronto da trilha {}: {}", slug, e.getMessage());
        }
        try {
            RoadmapGraph.Node recommended = roadmapService.nextRecommended(slug);
            return recommended == null ? null : recommended.id();
        } catch (Exception e) {
            return null;
        }
    }

    /** Meta diaria: minutos de foco, questoes e paginas precisam todos ser atingidos. */
    private boolean dailyGoalMet(StudyGoal goal) {
        try {
            LocalDateTime dayStart = LocalDate.now().atStartOfDay();
            int focus = nullSafeInt(sessionRepository.totalFocusMinutesSince(StudySession.Type.FOCUS, dayStart));
            long questions = attemptRepository.countSince(dayStart);
            int pages = pagesToday();
            boolean minutesOk = goal.getDailyMinutes() <= 0 || focus >= goal.getDailyMinutes();
            boolean questionsOk = goal.getDailyQuestions() <= 0 || questions >= goal.getDailyQuestions();
            boolean pagesOk = goal.getDailyPages() <= 0 || pages >= goal.getDailyPages();
            return focus > 0 && minutesOk && questionsOk && pagesOk;
        } catch (Exception e) {
            log.warn("Falha ao avaliar meta diaria: {}", e.getMessage());
            return false;
        }
    }

    private int pagesToday() {
        int maxPage = 0;
        for (ReadingProgress rp : nullSafe(readingProgressRepository.findAll())) {
            if (rp.getUpdatedAt() != null && !rp.getUpdatedAt().toLocalDate().equals(LocalDate.now())) continue;
            if (ReadingProgress.STATUS_DONE.equals(rp.getStatus())) {
                maxPage = Math.max(maxPage, Math.max(1, rp.getTotalPages()));
            } else {
                maxPage = Math.max(maxPage, rp.getCurrentPage());
            }
        }
        return maxPage;
    }

    private static int nullSafeInt(Integer value) {
        return value == null ? 0 : value;
    }

    private int sourceProgress(StudyPlanTask task, RoadmapNode node, LocalDateTime dayStart) {
        String type = task.getType();
        if (type == null) return 0;
        switch (type) {
            case StudyPlanTask.TYPE_READ_CONTENT:
                if (task.getSummaryId() == null) return 0;
                ReadingProgress rp = readingProgressRepository.findBySummaryId(task.getSummaryId()).orElse(null);
                if (rp == null) return 0;
                // "Concluir leitura" marca DONE; o resumo pode ter menos paginas que dailyPages,
                // entao a conclusao explicita deve satisfazer a tarefa.
                if (ReadingProgress.STATUS_DONE.equals(rp.getStatus())) {
                    return Math.max(Math.max(1, task.getTargetCount()), rp.getCurrentPage());
                }
                return rp.getCurrentPage();
            case StudyPlanTask.TYPE_ANSWER_QUESTIONS:
                if (task.getTopicId() != null) {
                    return (int) attemptRepository.countSinceAndTopic(dayStart, task.getTopicId());
                }
                return (int) attemptRepository.countSince(dayStart);
            case StudyPlanTask.TYPE_DO_EXERCISE:
                if (task.getTopicId() != null) {
                    return (int) Math.min(Math.max(1, task.getTargetCount()),
                            exerciseCompletionRepository.countCompletedByTopicSince(dayStart, task.getTopicId()));
                }
                if (task.getExerciseId() == null) return 0;
                return exerciseCompletionRepository.existsByExerciseId(task.getExerciseId())
                        ? Math.max(1, task.getTargetCount()) : 0;
            case StudyPlanTask.TYPE_REVIEW_FLASHCARDS:
                return (int) flashcardRepository.countReviewedSince(dayStart, task.getTopicId());
            case StudyPlanTask.TYPE_COMPLETE_NODE:
                return node != null && RoadmapService.STATUS_DONE.equals(node.getStatus()) ? 1 : 0;
            default:
                return 0;
        }
    }

    private boolean quizAccuracyMet(StudyPlanTask task, LocalDateTime dayStart) {
        if (task.getTargetCount() <= 0) return false;
        int required = task.getMinScore() > 0 ? task.getMinScore() : minQuizScore;
        long attempts = task.getTopicId() == null
                ? attemptRepository.countSince(dayStart)
                : attemptRepository.countSinceAndTopic(dayStart, task.getTopicId());
        if (attempts <= 0) {
            // Plano sem tentativas registradas ainda nao pode ser concluido por acerto.
            return false;
        }
        long correct = task.getTopicId() == null
                ? attemptRepository.countCorrectSince(dayStart)
                : attemptRepository.countCorrectSinceAndTopic(dayStart, task.getTopicId());
        long percent = Math.round(correct * 100.0 / attempts);
        return percent >= required;
    }

    private void updatePlanStatus(StudyPlan plan, List<StudyPlanTask> tasks, RoadmapNode node, boolean contentReady) {
        if ("FINISHED".equals(plan.getStatus())) {
            plan.setUpdatedAt(LocalDateTime.now());
            planRepository.save(plan);
            return;
        }
        boolean anyProgress = tasks.stream().anyMatch(t -> t.getProgressCount() > 0);
        boolean allDone = !tasks.isEmpty() && tasks.stream()
                .allMatch(t -> StudyPlanTask.STATUS_DONE.equals(t.getStatus()));

        // Gate de conclusao: conteudo real + acerto minimo do quiz + tarefas com meta.
        LocalDateTime dayStart = LocalDate.now().atStartOfDay();
        boolean quizMet = tasks.stream()
                .filter(t -> StudyPlanTask.TYPE_ANSWER_QUESTIONS.equals(t.getType()))
                .allMatch(t -> quizAccuracyMet(t, dayStart));
        boolean hasContentTasks = tasks.stream()
                .anyMatch(t -> !StudyPlanTask.TYPE_COMPLETE_NODE.equals(t.getType()) && t.getTargetCount() > 0);
        boolean nodeAlreadyDone = node != null && RoadmapService.STATUS_DONE.equals(node.getStatus());
        boolean gateSatisfied = nodeAlreadyDone || (node != null && contentReady && quizMet && hasContentTasks);

        // nunca rebaixa no ja DONE; auto-conclusao idempotente
        if (allDone && contentReady && gateSatisfied && node != null && !nodeAlreadyDone) {
            node.setStatus(RoadmapService.STATUS_DONE);
            node.setCompletedAt(LocalDateTime.now());
            nodeRepository.save(node);
        }

        if (nodeAlreadyDone && dailyGoalMet(goalService.get())) {
            plan.setStatus("DONE");
        } else if (allDone && gateSatisfied) {
            plan.setStatus("DONE");
        } else if (anyProgress) {
            plan.setStatus("ACTIVE");
        } else if (!"DONE".equals(plan.getStatus())) {
            plan.setStatus("PLANNED");
        }
        plan.setUpdatedAt(LocalDateTime.now());
        planRepository.save(plan);
    }

    private static String statusFor(int progress, int target) {
        if (target <= 0) return StudyPlanTask.STATUS_PENDING;
        if (progress >= target) return StudyPlanTask.STATUS_DONE;
        if (progress > 0) return StudyPlanTask.STATUS_IN_PROGRESS;
        return StudyPlanTask.STATUS_PENDING;
    }

    // ---------------- resolucao de no/topico/resumo ----------------

    private RoadmapNode resolvePlanNode(StudyPlan plan, String slug) {
        if (plan.getNodeId() != null) {
            RoadmapNode node = nodeRepository.findById(plan.getNodeId()).orElse(null);
            if (node != null) return node;
        }
        try {
            Long nextId = nextReadyNodeId(slug);
            if (nextId != null) {
                return nodeRepository.findById(nextId).orElse(null);
            }
        } catch (Exception ignored) {
            // trilha inexistente/vazia: plano continua sem no
        }
        return null;
    }

    private Summary resolveSummary(RoadmapNode node) {
        if (node == null) return null;
        Summary attached = null;
        try {
            attached = node.getSummary();
            if (attached != null) {
                // so reaproveita se ja estiver inicializado; proxy sem sessao cai aqui
                attached.getContent();
                return attached;
            }
        } catch (Exception ignored) {
            // proxy LazyInitializationException: getId() no proxy nao exige sessao
        }
        Long summaryId = null;
        if (attached != null) {
            try { summaryId = attached.getId(); } catch (Exception ignored) { summaryId = null; }
        }
        Summary summary = null;
        if (summaryId != null) {
            try {
                summary = summaryService.findInitializedById(summaryId);
            } catch (Exception ignored) {
                summary = null;
            }
        }
        if (summary == null && node.getTitle() != null) {
            try {
                summary = summaryService.findInitializedByTitle(node.getTitle());
            } catch (Exception ignored) {
                summary = null;
            }
        }
        return summary;
    }

    private Long topicIdOf(RoadmapNode node, Summary summary) {
        try {
            if (node != null && node.getTopic() != null) return node.getTopic().getId();
        } catch (Exception ignored) {
            // orphan topic reference
        }
        try {
            if (summary != null && summary.getTopic() != null) return summary.getTopic().getId();
        } catch (Exception ignored) {
            // orphan topic reference
        }
        return null;
    }

    // ---------------- payload ----------------

    private Map<String, Object> buildPayload(StudyPlan plan, RoadmapNode node, StudyGoal goal, String slug) {
        RoadmapProgress roadmapProgress;
        try {
            roadmapProgress = roadmapService.progress(slug);
        } catch (Exception e) {
            roadmapProgress = null;
        }

        Summary summary = resolveSummary(node);
        Long topicId = topicIdOf(node, summary);
        Map<String, Object> summaryMap = summaryToMap(node, summary);

        List<Map<String, Object>> questions = pickQuestions(topicId, Math.max(1, goal.getDailyQuestions()));
        List<Map<String, Object>> flashcards = pickFlashcards(topicId, 5);
        List<Map<String, Object>> exercises = pickExercises(topicId, Math.max(1, goal.getDailyExercises()));

        List<StudyPlanTask> allTasks = taskRepository.findByPlan_IdOrderByOrderIndexAscIdAsc(plan.getId());
        List<StudyPlanTask> tasks = tasksForNode(allTasks, plan);
        List<Map<String, Object>> taskMaps = tasks.stream().map(this::taskToMap).collect(Collectors.toList());

        int done = (int) tasks.stream()
                .filter(t -> StudyPlanTask.STATUS_DONE.equals(t.getStatus())).count();
        int total = tasks.size();
        double percent = total == 0 ? 0.0 : Math.round(done * 10000.0 / total) / 100.0;

        Map<String, Object> planMap = new LinkedHashMap<>();
        planMap.put("id", plan.getId());
        planMap.put("date", plan.getPlanDate() == null ? null : plan.getPlanDate().toString());
        planMap.put("roadmapSlug", plan.getRoadmapSlug());
        planMap.put("nodeId", plan.getNodeId());
        planMap.put("goalId", plan.getGoalId());
        planMap.put("status", plan.getStatus());
        planMap.put("doneTasks", done);
        planMap.put("totalTasks", total);
        planMap.put("percent", percent);

        Map<String, Object> planProgress = new LinkedHashMap<>();
        planProgress.put("done", done);
        planProgress.put("target", total);
        planProgress.put("percent", percent);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("roadmapSlug", slug);
        result.put("goal", goalToMap(goal));
        result.put("plan", planMap);
        result.put("tasks", taskMaps);
        result.put("planProgress", planProgress);
        result.put("progress", roadmapProgress == null ? null : progressToMap(roadmapProgress));
        result.put("nextNode", node == null ? null : nodeToMap(node));
        result.put("summary", summaryMap);
        result.put("questions", questions);
        result.put("flashcards", flashcards);
        result.put("exercises", exercises);
        result.put("criteria", buildCriteria(tasks, topicId));
        result.put("pack", buildPack(node, topicId, summary, exercises));
        result.put("stats", buildStats(slug, roadmapProgress));
        result.put("completedToday", completedToday(plan));
        result.put("dayStatus", dayStatus(plan, node, goal));
        result.put("goalMetToday", dailyGoalMet(goal));
        result.put("trailComplete", isTrailComplete(slug, node));
        RoadmapPath path = null;
        try {
            path = roadmapService.path(slug, node == null ? null : node.getId());
        } catch (Exception e) {
            log.warn("Falha ao calcular caminho visual da trilha {}: {}", slug, e.getMessage());
        }
        result.put("roadmapPath", path);
        return result;
    }

    private String dayStatus(StudyPlan plan, RoadmapNode node, StudyGoal goal) {
        if ("FINISHED".equals(plan.getStatus())) return "FINISHED";
        boolean nodeDone = node != null && RoadmapService.STATUS_DONE.equals(node.getStatus());
        boolean hasNext = nextReadyNodeId(plan.getRoadmapSlug()) != null;
        if (nodeDone) return hasNext ? "GOAL_MET" : "TRAIL_COMPLETE";
        boolean completedSomethingToday = !completedToday(plan).isEmpty();
        if (completedSomethingToday) return "ADVANCED";
        return "ACTIVE";
    }

    private boolean isTrailComplete(String slug, RoadmapNode node) {
        boolean nodeDone = node != null && RoadmapService.STATUS_DONE.equals(node.getStatus());
        return nodeDone && nextReadyNodeId(slug) == null;
    }

    private List<Map<String, Object>> completedToday(StudyPlan plan) {
        LocalDateTime dayStart = LocalDate.now().atStartOfDay();
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            org.example.entity.Roadmap roadmap = roadmapService.findBySlug(plan.getRoadmapSlug());
            if (roadmap == null || roadmap.getId() == null) return result;
            List<RoadmapNode> nodes = nodeRepository.findByRoadmap_IdOrderByLevelAscOrderIndexAscIdAsc(roadmap.getId());
            for (RoadmapNode n : nodes) {
                if (!RoadmapService.STATUS_DONE.equals(n.getStatus())
                        || n.getCompletedAt() == null || n.getCompletedAt().isBefore(dayStart)) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", n.getId());
                item.put("title", n.getTitle());
                item.put("status", n.getStatus());
                item.put("completedAt", n.getCompletedAt().toString());
                result.add(item);
            }
        } catch (Exception e) {
            log.warn("Falha ao listar nos concluidos hoje: {}", e.getMessage());
        }
        return result;
    }

    private Map<String, Object> buildCriteria(List<StudyPlanTask> tasks, Long topicId) {
        LocalDateTime dayStart = LocalDate.now().atStartOfDay();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("minQuizScore", minQuizScore);
        long attempts = topicId == null ? attemptRepository.countSince(dayStart)
                : attemptRepository.countSinceAndTopic(dayStart, topicId);
        long correct = topicId == null ? attemptRepository.countCorrectSince(dayStart)
                : attemptRepository.countCorrectSinceAndTopic(dayStart, topicId);
        int accuracy = attempts <= 0 ? 0 : (int) Math.round(correct * 100.0 / attempts);
        m.put("quizAttempts", attempts);
        m.put("quizCorrect", correct);
        m.put("quizAccuracyPercent", accuracy);
        m.put("quizMet", accuracy >= minQuizScore);
        long exercisesDone = topicId == null ? 0
                : exerciseCompletionRepository.countCompletedByTopicSince(dayStart, topicId);
        m.put("exercisesDoneToday", exercisesDone);
        StudyPlanTask quizTask = tasks.stream()
                .filter(t -> StudyPlanTask.TYPE_ANSWER_QUESTIONS.equals(t.getType()))
                .findFirst().orElse(null);
        m.put("quizRequired", quizTask == null ? 0 : quizTask.getTargetCount());
        return m;
    }

    private Map<String, Object> buildPack(RoadmapNode node, Long topicId, Summary summary,
                                          List<Map<String, Object>> exercises) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nodeId", node == null ? null : node.getId());
        m.put("topicId", topicId);
        m.put("summaryId", summary == null ? null : safeId(summary::getId));
        m.put("summaryComplete", ContentReadiness.isRealSummary(summary));
        m.put("docsUrl", node == null ? null : safeStr(node::getDocsUrl));
        NodeCoverage cov = null;
        try {
            if (coverageService != null && node != null) cov = coverageService.coverageOf(node);
        } catch (Exception e) {
            log.warn("Falha ao obter cobertura do pacote do no {}: {}", node.getId(), e.getMessage());
        }
        String contentStatus = cov == null ? ContentReadiness.STATUS_EMPTY : cov.contentStatus();
        m.put("contentStatus", contentStatus);
        m.put("contentMissing", cov == null ? List.of("resumo CCS real", "questoes reais", "flashcards reais", "exercicios reais", "docsUrl") : cov.missing());
        m.put("ready", ContentReadiness.STATUS_READY.equals(contentStatus));
        int questions = topicId == null ? 0 : realQuestions(topicId).size();
        int flashcards = topicId == null ? 0 : realFlashcards(topicId).size();
        int due = 0;
        if (topicId != null) {
            try {
                Set<Long> realIds = new HashSet<>(realFlashcardIds(topicId));
                due = (int) flashcardRepository.findDueByTopic(LocalDate.now(), topicId).stream()
                        .filter(f -> realIds.contains(f.getId())).count();
            } catch (Exception e) { log.warn("Falha ao contar flashcards devidos do pacote (topicId={}): {}", topicId, e.getMessage()); }
        }
        int exerciseCount = topicId == null ? 0 : realExercises(topicId).size();
        m.put("questions", questions);
        m.put("flashcards", flashcards);
        m.put("flashcardsDue", due);
        m.put("exercises", exerciseCount);
        return m;
    }

    private Map<String, Object> taskToMap(StudyPlanTask t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("type", t.getType());
        m.put("targetCount", t.getTargetCount());
        m.put("progressCount", t.getProgressCount());
        m.put("status", t.getStatus());
        m.put("summaryId", t.getSummaryId());
        m.put("exerciseId", t.getExerciseId());
        m.put("topicId", t.getTopicId());
        m.put("nodeId", t.getNodeId());
        m.put("minScore", t.getMinScore());
        m.put("orderIndex", t.getOrderIndex());
        return m;
    }

    private Map<String, Object> summaryToMap(RoadmapNode next, Summary summary) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (summary != null) {
            Long summaryId = safeId(() -> summary.getId());
            ReadingProgress rp = summaryId == null ? null : readingProgressRepository.findBySummaryId(summaryId).orElse(null);
            m.put("id", summaryId);
            m.put("title", safeStr(() -> summary.getTitle()));
            m.put("content", safeStr(() -> summary.getContent()));
            String sourceUrl = safeStr(() -> summary.getSourceUrl());
            m.put("sourceUrl", sourceUrl);
            m.put("docsUrl", next != null && safeStr(next::getDocsUrl) != null ? safeStr(next::getDocsUrl) : sourceUrl);
            m.put("topicId", topicIdOf(null, summary));
            m.put("currentPage", rp == null ? 0 : rp.getCurrentPage());
            m.put("totalPages", rp == null ? null : rp.getTotalPages());
        } else {
            m.put("id", null);
            m.put("title", next == null ? "Sem topico" : safeStr(next::getTitle));
            m.put("content", "Conteudo em preparacao para este topico.");
            m.put("sourceUrl", null);
            m.put("docsUrl", next == null ? null : safeStr(next::getDocsUrl));
            m.put("topicId", topicIdOf(next, null));
            m.put("currentPage", 0);
            m.put("totalPages", null);
        }
        return m;
    }

    private List<Question> realQuestions(Long topicId) {
        if (topicId == null) return List.of();
        if (catalogService != null) return catalogService.realQuestions(topicId);
        return nullSafe(questionRepository.findByTopicId(topicId));
    }

    private List<Flashcard> realFlashcards(Long topicId) {
        if (topicId == null) return List.of();
        if (catalogService != null) return catalogService.realFlashcards(topicId);
        return nullSafe(flashcardRepository.findByTopicId(topicId));
    }

    private List<Long> realFlashcardIds(Long topicId) {
        if (topicId == null) return List.of();
        if (catalogService != null) return catalogService.realFlashcardIds(topicId);
        return realFlashcards(topicId).stream().map(Flashcard::getId).filter(Objects::nonNull).toList();
    }

    private List<Exercise> realExercises(Long topicId) {
        if (topicId == null) return List.of();
        if (catalogService != null) return catalogService.realExercises(topicId);
        return nullSafe(exerciseRepository.findByTopicId(topicId));
    }

    private List<Map<String, Object>> pickQuestions(Long topicId, int limit) {
        if (topicId == null) return List.of();
        try {
            List<Question> all = realQuestions(topicId);
            return all.stream().limit(limit).map(q -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", q.getId());
                m.put("text", safeStr(q::getText));
                m.put("options", q.getOptions());
                m.put("difficulty", safeStr(q::getDifficulty));
                return m;
            }).collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Falha ao carregar questoes do plano (topicId={}): {}", topicId, e.getMessage());
            return List.of();
        }
    }

    private List<Map<String, Object>> pickFlashcards(Long topicId, int limit) {
        if (topicId == null) return List.of();
        try {
            Set<Long> realIds = new HashSet<>(realFlashcardIds(topicId));
            return nullSafe(flashcardRepository.findDueByTopic(LocalDate.now(), topicId)).stream()
                    .filter(f -> realIds.contains(f.getId()))
                    .limit(limit)
                    .map(f -> {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("id", f.getId());
                        m.put("front", safeStr(f::getFront));
                        m.put("back", safeStr(f::getBack));
                        return m;
                    }).collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Falha ao carregar flashcards do plano (topicId={}): {}", topicId, e.getMessage());
            return List.of();
        }
    }

    private List<Map<String, Object>> pickExercises(Long topicId, int limit) {
        if (topicId == null) return List.of();
        try {
            List<Exercise> all = realExercises(topicId);
            return all.stream().limit(limit).map(ex -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", ex.getId());
                m.put("title", safeStr(ex::getTitle));
                m.put("description", safeStr(ex::getDescription));
                m.put("difficulty", safeStr(ex::getDifficulty));
                return m;
            }).collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Falha ao carregar exercicios do plano (topicId={}): {}", topicId, e.getMessage());
            return List.of();
        }
    }

    private Map<String, Object> buildStats(String slug, RoadmapProgress progress) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime weekAgo = now.minus(7, ChronoUnit.DAYS);
        LocalDateTime todayStart = now.toLocalDate().atStartOfDay();
        int weekMinutes = 0;
        int todayMinutes = 0;
        int totalMinutes = 0;
        int streak = 0;
        try {
            Integer w = sessionRepository.totalFocusMinutesSince(StudySession.Type.FOCUS, weekAgo);
            Integer t = sessionRepository.totalFocusMinutesSince(StudySession.Type.FOCUS, todayStart);
            Integer all = sessionRepository.totalFocusMinutes(StudySession.Type.FOCUS);
            weekMinutes = w == null ? 0 : w;
            todayMinutes = t == null ? 0 : t;
            totalMinutes = all == null ? 0 : all;
            streak = computeStreak();
        } catch (Exception ignored) {
            // stats nao devem quebrar o plano do dia
        }

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("streakDays", streak);
        m.put("focusMinutesToday", todayMinutes);
        m.put("focusMinutesWeek", weekMinutes);
        m.put("focusMinutesTotal", totalMinutes);
        if (progress != null) {
            m.put("roadmapPercent", progress.percent());
            m.put("doneNodes", progress.doneNodes());
            m.put("totalNodes", progress.totalNodes());
            List<Map<String, Object>> sections = new ArrayList<>();
            for (RoadmapProgress.Section s : progress.sections()) {
                Map<String, Object> sm = new LinkedHashMap<>();
                sm.put("id", s.id());
                sm.put("title", s.title());
                sm.put("percent", s.percent());
                sm.put("doneNodes", s.doneNodes());
                sm.put("totalNodes", s.totalNodes());
                sections.add(sm);
            }
            m.put("sections", sections);
        }
        return m;
    }

    private int computeStreak() {
        List<StudySession> sessions = sessionRepository.findAll();
        if (sessions == null || sessions.isEmpty()) return 0;
        Set<LocalDate> days = sessions.stream()
                .filter(s -> s.getType() == StudySession.Type.FOCUS && s.getStartTime() != null)
                .map(s -> s.getStartTime().toLocalDate())
                .collect(Collectors.toSet());
        int streak = 0;
        LocalDate cursor = LocalDate.now();
        if (!days.contains(cursor) && days.contains(cursor.minusDays(1))) {
            cursor = cursor.minusDays(1);
        }
        while (days.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private Map<String, Object> goalToMap(StudyGoal g) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("roadmapSlug", g.getRoadmapSlug());
        m.put("dailyMinutes", g.getDailyMinutes());
        m.put("weeklyHours", g.getWeeklyHours());
        m.put("weeklyNodes", g.getWeeklyNodes());
        m.put("dailyPages", g.getDailyPages());
        m.put("dailyQuestions", g.getDailyQuestions());
        m.put("dailyExercises", g.getDailyExercises());
        return m;
    }

    private Map<String, Object> progressToMap(RoadmapProgress p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("slug", p.slug());
        m.put("title", p.title());
        m.put("percent", p.percent());
        m.put("doneNodes", p.doneNodes());
        m.put("totalNodes", p.totalNodes());
        m.put("inProgressNodes", p.inProgressNodes());
        return m;
    }

    private Map<String, Object> nodeToMap(RoadmapNode n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", safeId(n::getId));
        m.put("title", safeStr(n::getTitle));
        m.put("description", safeStr(n::getDescription));
        Long summaryId = null;
        try { summaryId = n.getSummary() == null ? null : n.getSummary().getId(); } catch (Exception ignored) { summaryId = null; }
        Long topicId = null;
        try { topicId = n.getTopic() == null ? null : n.getTopic().getId(); } catch (Exception ignored) { topicId = null; }
        m.put("summaryId", summaryId);
        m.put("topicId", topicId);
        m.put("docsUrl", safeStr(n::getDocsUrl));
        m.put("status", safeStr(n::getStatus));
        return m;
    }

    private static <T> List<T> nullSafe(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static Long safeId(java.util.function.Supplier<Long> s) {
        try { return s.get(); } catch (Exception e) { return null; }
    }

    private static String safeStr(java.util.function.Supplier<String> s) {
        try { return s.get(); } catch (Exception e) { return null; }
    }
}
