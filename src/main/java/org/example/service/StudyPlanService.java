package org.example.service;

import org.example.dto.RoadmapGraph;
import org.example.dto.RoadmapProgress;
import org.example.entity.*;
import org.example.repository.*;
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

    @Transactional
    public Map<String, Object> today(String slug) {
        StudyGoal goal = goalService.get();
        String effectiveSlug = (slug == null || slug.isBlank()) ? goal.getRoadmapSlug() : slug.trim();
        if (effectiveSlug == null || effectiveSlug.isBlank()) effectiveSlug = "backend";

        LocalDate date = LocalDate.now();
        String finalSlug = effectiveSlug;
        StudyPlan plan = planRepository.findByPlanDateAndRoadmapSlug(date, effectiveSlug)
                .orElseGet(() -> {
                    StudyPlan p = new StudyPlan();
                    p.setPlanDate(date);
                    p.setRoadmapSlug(finalSlug);
                    p.setGoalId(goal.getId());
                    p.setStatus("PLANNED");
                    return planRepository.save(p);
                });

        RoadmapNode node = resolvePlanNode(plan, effectiveSlug);
        if (node != null && !Objects.equals(plan.getNodeId(), node.getId())) {
            plan.setNodeId(node.getId());
            plan = planRepository.save(plan);
        }

        if (taskRepository.countByPlan_Id(plan.getId()) == 0) {
            createTasks(plan, node, goal);
        }
        refreshPlan(plan);

        return buildPayload(plan, node, goal, effectiveSlug);
    }

    @Transactional
    public Map<String, Object> refresh(Long planId) {
        StudyPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("StudyPlan not found: " + planId));
        refreshPlan(plan);
        StudyGoal goal = goalService.get();
        RoadmapNode node = plan.getNodeId() == null ? null : nodeRepository.findById(plan.getNodeId()).orElse(null);
        return buildPayload(plan, node, goal, plan.getRoadmapSlug());
    }

    @Transactional
    public int refreshToday() {
        List<StudyPlan> plans = planRepository.findByPlanDate(LocalDate.now());
        for (StudyPlan plan : plans) {
            refreshPlan(plan);
        }
        return plans.size();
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
        List<StudyPlanTask> tasks = taskRepository.findByPlan_IdOrderByOrderIndexAscIdAsc(plan.getId());
        updatePlanStatus(plan, tasks, resolvePlanNode(plan, plan.getRoadmapSlug()));
        return taskToMap(task);
    }

    // ---------------- criacao de tarefas ----------------

    private void createTasks(StudyPlan plan, RoadmapNode node, StudyGoal goal) {
        Summary summary = resolveSummary(node);
        Long summaryId = summary == null ? null : summary.getId();
        Long topicId = topicIdOf(node, summary);

        List<StudyPlanTask> tasks = new ArrayList<>();
        int order = 0;

        // 1) leitura
        StudyPlanTask read = newTask(plan, StudyPlanTask.TYPE_READ_CONTENT, order++, goal.getDailyPages(), topicId);
        read.setSummaryId(summaryId);
        if (summaryId == null) {
            read.setTargetCount(0);
            read.setStatus(StudyPlanTask.STATUS_DONE);
        }
        tasks.add(read);

        // 2) questoes (alvo ajustado ao disponivel)
        int availableQuestions = topicId == null ? 0 : nullSafe(questionRepository.findByTopicId(topicId)).size();
        StudyPlanTask questions = newTask(plan, StudyPlanTask.TYPE_ANSWER_QUESTIONS, order++,
                Math.min(goal.getDailyQuestions(), availableQuestions), topicId);
        tasks.add(questions);

        // 3) exercicio
        List<Exercise> exercises = topicId == null ? List.of() : nullSafe(exerciseRepository.findByTopicId(topicId));
        int exerciseTarget = Math.min(goal.getDailyExercises(), exercises.size());
        StudyPlanTask exercise = newTask(plan, StudyPlanTask.TYPE_DO_EXERCISE, order++, exerciseTarget, topicId);
        exercise.setExerciseId(exercises.isEmpty() ? null : exercises.get(0).getId());
        tasks.add(exercise);

        // 4) revisao de flashcards (alvo ajustado aos devidos)
        long due = topicId == null ? 0 : flashcardRepository.findDueByTopic(LocalDate.now(), topicId).size();
        StudyPlanTask flashcards = newTask(plan, StudyPlanTask.TYPE_REVIEW_FLASHCARDS, order++,
                (int) Math.min(3, due), topicId);
        tasks.add(flashcards);

        // 5) conclusao do no
        StudyPlanTask completeNode = newTask(plan, StudyPlanTask.TYPE_COMPLETE_NODE, order, 1, topicId);
        completeNode.setStatus(StudyPlanTask.STATUS_PENDING);
        tasks.add(completeNode);

        for (StudyPlanTask task : tasks) {
            if (task.getTargetCount() <= 0) {
                task.setProgressCount(0);
                task.setStatus(StudyPlanTask.STATUS_DONE);
            }
            taskRepository.save(task);
        }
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
            int source = sourceProgress(task, node, todayStart);
            int target = Math.max(0, task.getTargetCount());
            int progress = Math.max(0, Math.min(Math.max(source, task.getProgressCount()), target));
            if (target <= 0) {
                progress = 0;
            }
            task.setProgressCount(progress);
            task.setStatus(statusFor(progress, target));
            taskRepository.save(task);
        }

        // A tarefa COMPLETE_NODE nao pode bloquear a propria conclusao do no:
        // quando todas as demais tarefas estao DONE, o no e concluido (idempotente).
        boolean othersDone = tasks.stream()
                .filter(t -> !StudyPlanTask.TYPE_COMPLETE_NODE.equals(t.getType()))
                .allMatch(t -> StudyPlanTask.STATUS_DONE.equals(t.getStatus()));
        boolean hasContentTasks = tasks.stream()
                .anyMatch(t -> !StudyPlanTask.TYPE_COMPLETE_NODE.equals(t.getType()) && t.getTargetCount() > 0);
        if (node != null && ((othersDone && hasContentTasks) || RoadmapService.STATUS_DONE.equals(node.getStatus()))) {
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
                return rp == null ? 0 : rp.getCurrentPage();
            case StudyPlanTask.TYPE_ANSWER_QUESTIONS:
                if (task.getTopicId() != null) {
                    return (int) attemptRepository.countSinceAndTopic(dayStart, task.getTopicId());
                }
                return (int) attemptRepository.countSince(dayStart);
            case StudyPlanTask.TYPE_DO_EXERCISE:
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

    private void updatePlanStatus(StudyPlan plan, List<StudyPlanTask> tasks, RoadmapNode node) {
        boolean anyProgress = tasks.stream().anyMatch(t -> t.getProgressCount() > 0);
        boolean allDone = !tasks.isEmpty() && tasks.stream()
                .allMatch(t -> StudyPlanTask.STATUS_DONE.equals(t.getStatus()));

        // nunca rebaixa no ja DONE; auto-conclusao idempotente
        if (allDone && node != null && !RoadmapService.STATUS_DONE.equals(node.getStatus())) {
            node.setStatus(RoadmapService.STATUS_DONE);
            node.setCompletedAt(LocalDateTime.now());
            nodeRepository.save(node);
        }

        if (allDone) {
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
        Summary summary = node.getSummary();
        if (summary == null && node.getTitle() != null) {
            summary = summaryRepository.findFirstByTitleIgnoreCase(node.getTitle()).orElse(null);
        }
        return summary;
    }

    private Long topicIdOf(RoadmapNode node, Summary summary) {
        if (node != null && node.getTopic() != null) return node.getTopic().getId();
        if (summary != null && summary.getTopic() != null) return summary.getTopic().getId();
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
        result.put("stats", buildStats(slug, roadmapProgress));
        return result;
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
        m.put("orderIndex", t.getOrderIndex());
        return m;
    }

    private Map<String, Object> summaryToMap(RoadmapNode next, Summary summary) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (summary != null) {
            ReadingProgress rp = readingProgressRepository.findBySummaryId(summary.getId()).orElse(null);
            m.put("id", summary.getId());
            m.put("title", summary.getTitle());
            m.put("content", summary.getContent());
            m.put("sourceUrl", summary.getSourceUrl());
            m.put("docsUrl", next != null && next.getDocsUrl() != null ? next.getDocsUrl() : summary.getSourceUrl());
            m.put("topicId", summary.getTopic() == null ? null : summary.getTopic().getId());
            m.put("currentPage", rp == null ? 0 : rp.getCurrentPage());
            m.put("totalPages", rp == null ? null : rp.getTotalPages());
        } else {
            m.put("id", null);
            m.put("title", next == null ? "Sem topico" : next.getTitle());
            m.put("content", "Conteudo em preparacao para este topico.");
            m.put("sourceUrl", null);
            m.put("docsUrl", next == null ? null : next.getDocsUrl());
            m.put("topicId", next == null || next.getTopic() == null ? null : next.getTopic().getId());
            m.put("currentPage", 0);
            m.put("totalPages", null);
        }
        return m;
    }

    private List<Map<String, Object>> pickQuestions(Long topicId, int limit) {
        if (topicId == null) return List.of();
        List<Question> all = nullSafe(questionRepository.findByTopicId(topicId));
        return all.stream().limit(limit).map(q -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", q.getId());
            m.put("text", q.getText());
            m.put("options", q.getOptions());
            m.put("difficulty", q.getDifficulty());
            return m;
        }).collect(Collectors.toList());
    }

    private List<Map<String, Object>> pickFlashcards(Long topicId, int limit) {
        if (topicId == null) return List.of();
        return nullSafe(flashcardRepository.findDueByTopic(LocalDate.now(), topicId)).stream()
                .limit(limit)
                .map(f -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", f.getId());
                    m.put("front", f.getFront());
                    m.put("back", f.getBack());
                    return m;
                }).collect(Collectors.toList());
    }

    private List<Map<String, Object>> pickExercises(Long topicId, int limit) {
        if (topicId == null) return List.of();
        List<Exercise> all = nullSafe(exerciseRepository.findByTopicId(topicId));
        return all.stream().limit(limit).map(ex -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ex.getId());
            m.put("title", ex.getTitle());
            m.put("description", ex.getDescription());
            m.put("difficulty", ex.getDifficulty());
            return m;
        }).collect(Collectors.toList());
    }

    private Map<String, Object> buildStats(String slug, RoadmapProgress progress) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime weekAgo = now.minus(7, ChronoUnit.DAYS);
        LocalDateTime todayStart = now.toLocalDate().atStartOfDay();
        Integer weekMinutes = sessionRepository.totalFocusMinutesSince(weekAgo);
        Integer todayMinutes = sessionRepository.totalFocusMinutesSince(todayStart);
        Integer totalMinutes = sessionRepository.totalFocusMinutes();
        int streak = computeStreak();

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("streakDays", streak);
        m.put("focusMinutesToday", todayMinutes == null ? 0 : todayMinutes);
        m.put("focusMinutesWeek", weekMinutes == null ? 0 : weekMinutes);
        m.put("focusMinutesTotal", totalMinutes == null ? 0 : totalMinutes);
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
        m.put("id", n.getId());
        m.put("title", n.getTitle());
        m.put("description", n.getDescription());
        m.put("summaryId", n.getSummary() == null ? null : n.getSummary().getId());
        m.put("topicId", n.getTopic() == null ? null : n.getTopic().getId());
        m.put("docsUrl", n.getDocsUrl());
        m.put("status", n.getStatus());
        return m;
    }

    private static <T> List<T> nullSafe(List<T> list) {
        return list == null ? List.of() : list;
    }
}
