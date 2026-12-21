package org.example.service;

import org.example.dto.RoadmapGraph;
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
    private final SummaryRepository summaryRepository;
    private final QuestionRepository questionRepository;
    private final QuestionAttemptRepository attemptRepository;
    private final FlashcardRepository flashcardRepository;
    private final ExerciseRepository exerciseRepository;
    private final RoadmapNodeRepository nodeRepository;
    private final StudyPlanRepository planRepository;
    private final StudyPlanTaskRepository taskRepository;
    private final ReadingProgressRepository readingProgressRepository;
    private final ExerciseCompletionRepository exerciseCompletionRepository;

    @org.springframework.beans.factory.annotation.Value("${studynotify.study-plan.min-quiz-score:70}")
    private int minQuizScore = 70;

    /** Numero maximo de exercicios do no incluidos no pacote do dia. */
    @org.springframework.beans.factory.annotation.Value("${studynotify.study-plan.daily-exercise-cap:2}")
    private int dailyExerciseCap = 2;

    public StudyPlanService(RoadmapService roadmapService,
                            StudyGoalService goalService,
                            StudySessionRepository sessionRepository,
                            SummaryRepository summaryRepository,
                            QuestionRepository questionRepository,
                            QuestionAttemptRepository attemptRepository,
                            FlashcardRepository flashcardRepository,
                            ExerciseRepository exerciseRepository,
                            RoadmapNodeRepository nodeRepository,
                            StudyPlanRepository planRepository,
                            StudyPlanTaskRepository taskRepository,
                            ReadingProgressRepository readingProgressRepository,
                            ExerciseCompletionRepository exerciseCompletionRepository) {
        this.roadmapService = roadmapService;
        this.goalService = goalService;
        this.sessionRepository = sessionRepository;
        this.summaryRepository = summaryRepository;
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

            RoadmapNode node = resolvePlanNode(plan, effectiveSlug);
            if (node != null && !Objects.equals(plan.getNodeId(), node.getId())) {
                try {
                    plan.setNodeId(node.getId());
                    plan = planRepository.save(plan);
                } catch (Exception e) {
                    log.warn("Falha ao atualizar nodeId do plano {}: {}", plan.getId(), e.getMessage());
                }
            }

            try {
                ensureTasks(plan, node, goal);
            } catch (Exception e) {
                log.warn("Falha ao criar tarefas do plano {}: {}", plan.getId(), e.getMessage(), e);
            }
            try {
                refreshPlan(plan);
            } catch (Exception e) {
                log.warn("Falha ao atualizar progresso do plano {}: {}", plan.getId(), e.getMessage(), e);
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
        try {
            refreshPlan(plan);
        } catch (Exception e) {
            log.warn("Falha ao atualizar plano {}: {}", planId, e.getMessage(), e);
        }
        StudyGoal goal = goalService.get();
        RoadmapNode node = plan.getNodeId() == null ? null : nodeRepository.findById(plan.getNodeId()).orElse(null);
        return buildPayload(plan, node, goal, plan.getRoadmapSlug());
    }

    public int refreshToday() {
        try {
            List<StudyPlan> plans = planRepository.findByPlanDate(LocalDate.now());
            int refreshed = 0;
            for (StudyPlan plan : plans) {
                try {
                    refreshPlan(plan);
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
            refreshPlan(plan);
        } catch (Exception e) {
            log.warn("Falha ao recalcular status do plano {} apos ajuste da tarefa {}: {}", plan.getId(), taskId, e.getMessage(), e);
        }
        return taskToMap(taskRepository.findById(taskId).orElse(task));
    }

    // ---------------- criacao de tarefas ----------------

    private void ensureTasks(StudyPlan plan, RoadmapNode node, StudyGoal goal) {
        List<StudyPlanTask> existing = taskRepository.findByPlan_IdOrderByOrderIndexAscIdAsc(plan.getId());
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
        int order = existing.stream().mapToInt(StudyPlanTask::getOrderIndex).max().orElse(-1) + 1;

        if (!present.contains(StudyPlanTask.TYPE_READ_CONTENT)) {
            StudyPlanTask read = newTask(plan, StudyPlanTask.TYPE_READ_CONTENT, order++, goal.getDailyPages(), topicId);
            read.setSummaryId(summaryId);
            if (summaryId == null) { read.setTargetCount(0); read.setStatus(StudyPlanTask.STATUS_DONE); }
            saveTask(read);
        }
        if (!present.contains(StudyPlanTask.TYPE_ANSWER_QUESTIONS)) {
            int availableQuestions = topicId == null ? 0 : nullSafe(questionRepository.findByTopicId(topicId)).size();
            StudyPlanTask questions = newTask(plan, StudyPlanTask.TYPE_ANSWER_QUESTIONS, order++,
                    Math.min(goal.getDailyQuestions(), availableQuestions), topicId);
            questions.setMinScore(minQuizScore);
            saveTask(questions);
        }
        if (!present.contains(StudyPlanTask.TYPE_DO_EXERCISE)) {
            List<Exercise> exercises = topicId == null ? List.of() : nullSafe(exerciseRepository.findByTopicId(topicId));
            int exerciseTarget = Math.min(Math.min(goal.getDailyExercises(), dailyExerciseCap), exercises.size());
            StudyPlanTask exercise = newTask(plan, StudyPlanTask.TYPE_DO_EXERCISE, order++, exerciseTarget, topicId);
            exercise.setExerciseId(exercises.isEmpty() ? null : exercises.get(0).getId());
            saveTask(exercise);
        }
        if (!present.contains(StudyPlanTask.TYPE_REVIEW_FLASHCARDS)) {
            long due = 0;
            try { due = topicId == null ? 0 : flashcardRepository.findDueByTopic(LocalDate.now(), topicId).size(); }
            catch (Exception e) { log.warn("Falha ao contar flashcards devidos (topicId={}): {}", topicId, e.getMessage()); }
            StudyPlanTask flashcards = newTask(plan, StudyPlanTask.TYPE_REVIEW_FLASHCARDS, order++,
                    (int) Math.min(3, due), topicId);
            saveTask(flashcards);
        }
        if (!present.contains(StudyPlanTask.TYPE_COMPLETE_NODE)) {
            saveTask(newTask(plan, StudyPlanTask.TYPE_COMPLETE_NODE, order, 1, topicId));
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

    private void saveTask(StudyPlanTask task) {
        if (task.getTargetCount() <= 0) {
            task.setProgressCount(0);
            task.setStatus(StudyPlanTask.STATUS_DONE);
        }
        taskRepository.save(task);
    }

    private StudyPlanTask newTask(StudyPlan plan, String type, int order, int target, Long topicId) {
        StudyPlanTask task = new StudyPlanTask();
        task.setPlan(plan);
        task.setType(type);
        task.setTargetCount(Math.max(0, target));
        task.setProgressCount(0);
        task.setStatus(StudyPlanTask.STATUS_PENDING);
        task.setTopicId(topicId);
        task.setOrderIndex(order);
        return task;
    }

    // ---------------- progresso ----------------

    private void refreshPlan(StudyPlan plan) {
        List<StudyPlanTask> tasks = taskRepository.findByPlan_IdOrderByOrderIndexAscIdAsc(plan.getId());
        RoadmapNode node = resolvePlanNode(plan, plan.getRoadmapSlug());
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();

        for (StudyPlanTask task : tasks) {
            try {
                int source = sourceProgress(task, node, todayStart);
                int target = Math.max(0, task.getTargetCount());
                int progress = Math.max(0, Math.min(Math.max(source, task.getProgressCount()), target));
                if (target <= 0) {
                    progress = 0;
                }
                task.setProgressCount(progress);
                task.setStatus(statusFor(progress, target));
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
        if (node != null && ((othersDone && hasContentTasks && quizMet)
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

        updatePlanStatus(plan, tasks, node);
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
        int required = task.getMinScore();
        if (required <= 0 || task.getTargetCount() <= 0) return true;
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

    private void updatePlanStatus(StudyPlan plan, List<StudyPlanTask> tasks, RoadmapNode node) {
        boolean anyProgress = tasks.stream().anyMatch(t -> t.getProgressCount() > 0);
        boolean allDone = !tasks.isEmpty() && tasks.stream()
                .allMatch(t -> StudyPlanTask.STATUS_DONE.equals(t.getStatus()));

        // Gate de conclusao: acerto minimo do quiz e presenca de tarefas de conteudo.
        // No ja DONE (de dia anterior) nao e reavaliado.
        LocalDateTime dayStart = LocalDate.now().atStartOfDay();
        boolean quizMet = tasks.stream()
                .filter(t -> StudyPlanTask.TYPE_ANSWER_QUESTIONS.equals(t.getType()))
                .allMatch(t -> quizAccuracyMet(t, dayStart));
        boolean hasContentTasks = tasks.stream()
                .anyMatch(t -> !StudyPlanTask.TYPE_COMPLETE_NODE.equals(t.getType()) && t.getTargetCount() > 0);
        boolean nodeAlreadyDone = node != null && RoadmapService.STATUS_DONE.equals(node.getStatus());
        boolean gateSatisfied = nodeAlreadyDone || node == null || (quizMet && hasContentTasks);

        // nunca rebaixa no ja DONE; auto-conclusao idempotente
        if (allDone && gateSatisfied && node != null && !nodeAlreadyDone) {
            node.setStatus(RoadmapService.STATUS_DONE);
            node.setCompletedAt(LocalDateTime.now());
            nodeRepository.save(node);
        }

        if (allDone && gateSatisfied) {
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
        if (target <= 0) return StudyPlanTask.STATUS_DONE;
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
            RoadmapGraph.Node next = roadmapService.nextRecommended(slug);
            if (next != null && next.id() != null) {
                return nodeRepository.findById(next.id()).orElse(null);
            }
        } catch (Exception ignored) {
            // trilha inexistente/vazia: plano continua sem no
        }
        return null;
    }

    private Summary resolveSummary(RoadmapNode node) {
        if (node == null) return null;
        Summary summary = null;
        try {
            summary = node.getSummary();
            if (summary != null) {
                // force init to detect broken lazy proxy / orphan FK
                summary.getId();
            }
        } catch (Exception ignored) {
            summary = null;
        }
        if (summary == null && node.getTitle() != null) {
            try {
                summary = summaryRepository.findFirstByTitleIgnoreCase(node.getTitle()).orElse(null);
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

        List<StudyPlanTask> tasks = taskRepository.findByPlan_IdOrderByOrderIndexAscIdAsc(plan.getId());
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
        m.put("summaryComplete", summary != null && ContentCoverageService.isComplete(summary.getContent()));
        m.put("docsUrl", node == null ? null : safeStr(node::getDocsUrl));
        int questions = topicId == null ? 0 : nullSafe(questionRepository.findByTopicId(topicId)).size();
        int flashcards = 0;
        int due = 0;
        if (topicId != null) {
            try { flashcards = (int) flashcardRepository.countByTopicId(topicId); }
            catch (Exception e) { log.warn("Falha ao contar flashcards do pacote (topicId={}): {}", topicId, e.getMessage()); }
        }
        if (topicId != null) {
            try { due = flashcardRepository.findDueByTopic(LocalDate.now(), topicId).size(); }
            catch (Exception e) { log.warn("Falha ao contar flashcards devidos do pacote (topicId={}): {}", topicId, e.getMessage()); }
        }
        int exerciseCount = 0;
        if (topicId != null) {
            try { exerciseCount = nullSafe(exerciseRepository.findByTopicId(topicId)).size(); }
            catch (Exception e) { log.warn("Falha ao contar exercicios do pacote (topicId={}): {}", topicId, e.getMessage()); }
        }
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

    private List<Map<String, Object>> pickQuestions(Long topicId, int limit) {
        if (topicId == null) return List.of();
        try {
            List<Question> all = nullSafe(questionRepository.findByTopicId(topicId));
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
            return nullSafe(flashcardRepository.findDueByTopic(LocalDate.now(), topicId)).stream()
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
            List<Exercise> all = nullSafe(exerciseRepository.findByTopicId(topicId));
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
