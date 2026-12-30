package org.example.service;

import org.example.dto.RoadmapGraph;
import org.example.dto.RoadmapProgress;
import org.example.entity.Exercise;
import org.example.entity.Question;
import org.example.entity.ReadingProgress;
import org.example.entity.RoadmapNode;
import org.example.entity.StudyGoal;
import org.example.entity.StudyPlan;
import org.example.entity.StudyPlanTask;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.example.repository.ExerciseCompletionRepository;
import org.example.repository.ExerciseRepository;
import org.example.repository.FlashcardRepository;
import org.example.repository.QuestionAttemptRepository;
import org.example.repository.QuestionRepository;
import org.example.repository.ReadingProgressRepository;
import org.example.repository.RoadmapNodeRepository;
import org.example.repository.StudyGoalRepository;
import org.example.repository.StudyPlanRepository;
import org.example.repository.StudyPlanTaskRepository;
import org.example.repository.StudySessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudyPlanServiceTest {

    @Mock private RoadmapService roadmapService;
    @Mock private StudyGoalService goalService;
    @Mock private StudySessionRepository sessionRepository;
    @Mock private SummaryService summaryService;
    @Mock private QuestionRepository questionRepository;
    @Mock private QuestionAttemptRepository attemptRepository;
    @Mock private FlashcardRepository flashcardRepository;
    @Mock private ExerciseRepository exerciseRepository;
    @Mock private RoadmapNodeRepository nodeRepository;
    @Mock private StudyPlanRepository planRepository;
    @Mock private StudyPlanTaskRepository taskRepository;
    @Mock private ReadingProgressRepository readingProgressRepository;
    @Mock private ExerciseCompletionRepository exerciseCompletionRepository;
    @Mock private ContentCoverageService coverageService;

    private StudyPlanService service;
    private StudyGoal goal;
    private RoadmapNode node;
    private org.example.entity.Topic topic;
    private int questionCounter;
    private final List<StudyPlanTask> savedTasks = new ArrayList<>();
    private final long[] taskId = {1};

    @BeforeEach
    void setUp() {
        service = new StudyPlanService(roadmapService, goalService, sessionRepository,
                summaryService, questionRepository, attemptRepository, flashcardRepository, exerciseRepository,
                nodeRepository, planRepository, taskRepository, readingProgressRepository,
                exerciseCompletionRepository, coverageService);

        goal = new StudyGoal();
        goal.setId(9L);
        goal.setRoadmapSlug("backend");
        goal.setDailyPages(2);
        goal.setDailyQuestions(10);
        goal.setDailyExercises(1);

        Topic topic = new Topic();
        topic.setId(7L);
        topic.setName("HTTP, DNS e redes");
        this.topic = topic;

        Summary summary = new Summary();
        summary.setId(100L);
        summary.setTitle("HTTP, DNS e redes");
        summary.setContent("conteudo");
        summary.setTopic(topic);

        node = new RoadmapNode();
        node.setId(5L);
        node.setTitle("HTTP, DNS e redes");
        node.setStatus("IN_PROGRESS");
        node.setSummary(summary);
        node.setTopic(topic);

        lenient().when(goalService.get()).thenReturn(goal);
        lenient().when(nodeRepository.findById(5L)).thenReturn(Optional.of(node));
        lenient().when(planRepository.save(any(StudyPlan.class))).thenAnswer(i -> {
            StudyPlan p = i.getArgument(0);
            if (p.getId() == null) p.setId(1L);
            return p;
        });
        lenient().when(taskRepository.save(any(StudyPlanTask.class))).thenAnswer(i -> {
            StudyPlanTask t = i.getArgument(0);
            if (t.getId() == null) {
                t.setId(taskId[0]++);
                savedTasks.add(t);
            }
            return t;
        });
        lenient().when(taskRepository.findByPlan_IdOrderByOrderIndexAscIdAsc(anyLong()))
                .thenAnswer(i -> new ArrayList<>(savedTasks));
        lenient().when(taskRepository.countByPlan_Id(anyLong())).thenReturn(0L);

        questionCounter = 0;
        lenient().when(questionRepository.findByTopicId(7L)).thenReturn(List.of(q(), q(), q(), q(), q()));
        lenient().when(exerciseRepository.findByTopicId(7L)).thenReturn(List.of(exercise()));
        List<org.example.entity.Flashcard> cards = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            org.example.entity.Flashcard f = new org.example.entity.Flashcard();
            f.setId(40L + i);
            f.setFront("Frente " + i + " de " + topic.getName() + "?");
            f.setBack("Verso " + i);
            f.setTopic(topic);
            cards.add(f);
        }
        lenient().when(flashcardRepository.findByTopicId(7L)).thenReturn(cards);
        lenient().when(flashcardRepository.findDueByTopic(any(), anyLong())).thenReturn(cards);
        lenient().when(summaryService.findInitializedById(100L)).thenReturn(summary);
        lenient().when(summaryService.findInitializedByTitle("HTTP, DNS e redes")).thenReturn(summary);
        lenient().when(readingProgressRepository.findBySummaryId(100L)).thenReturn(Optional.empty());
        lenient().when(attemptRepository.countSinceAndTopic(any(), anyLong())).thenReturn(0L);
        lenient().when(attemptRepository.countCorrectSinceAndTopic(any(), anyLong())).thenReturn(0L);
        lenient().when(flashcardRepository.countReviewedSince(any(), anyLong())).thenReturn(0L);
        lenient().when(exerciseCompletionRepository.existsByExerciseId(anyLong())).thenReturn(false);
        lenient().when(sessionRepository.totalFocusMinutesSince(any(), any())).thenReturn(0);
        lenient().when(sessionRepository.totalFocusMinutes(any())).thenReturn(0);
        lenient().when(sessionRepository.findAll()).thenReturn(List.of());
        lenient().when(coverageService.coverageOf(any(RoadmapNode.class))).thenReturn(readyCoverage(5L));
        lenient().when(roadmapService.path(any(), any())).thenReturn(null);
        lenient().when(roadmapService.findBySlug(any())).thenReturn(null);
        lenient().when(roadmapService.nextRecommended(any())).thenReturn(null);
    }

    private org.example.dto.NodeCoverage readyCoverage(Long nodeId) {
        return new org.example.dto.NodeCoverage(nodeId, "backend", "HTTP, DNS e redes", 7L,
                "HTTP, DNS e redes", 100L, true, 8, 5, 2, "https://docs", true, true,
                List.of(), ContentReadiness.STATUS_READY, 8, 5, 2);
    }

    private Question q() {
        Question question = new Question();
        question.setId(20L + (++questionCounter));
        question.setText("Questao especifica " + questionCounter + " de " + topic.getName() + "?");
        question.setOptions(List.of("a", "b", "c", "d"));
        question.setTopic(topic);
        return question;
    }

    private Exercise exercise() {
        Exercise e = new Exercise();
        e.setId(30L);
        e.setTitle("exercicio especifico de " + topic.getName());
        e.setTopic(topic);
        return e;
    }

    private RoadmapGraph.Node nextNode() {
        return new RoadmapGraph.Node(5L, null, "HTTP, DNS e redes", "d", "TOPIC", 1, 1, 4.0,
                "IN_PROGRESS", null, 100L, 7L, "https://docs", null);
    }

    private RoadmapProgress progress() {
        return new RoadmapProgress("backend", "Backend", 10, 2, 1, 20.0, List.of());
    }

    @Test
    void today_createsPersistedPlanWithAdjustedTasks() {
        when(planRepository.findFirstByPlanDateAndRoadmapSlugOrderByIdDesc(LocalDate.now(), "backend")).thenReturn(Optional.empty());
        when(roadmapService.nextRecommended("backend")).thenReturn(nextNode());
        when(roadmapService.progress("backend")).thenReturn(progress());

        Map<String, Object> result = service.today("backend");

        assertNotNull(result.get("plan"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tasks = (List<Map<String, Object>>) result.get("tasks");
        assertEquals(5, tasks.size());
        Map<String, Object> read = tasks.stream().filter(t -> "READ_CONTENT".equals(t.get("type"))).findFirst().orElseThrow();
        Map<String, Object> questions = tasks.stream().filter(t -> "ANSWER_QUESTIONS".equals(t.get("type"))).findFirst().orElseThrow();
        Map<String, Object> exercise = tasks.stream().filter(t -> "DO_EXERCISE".equals(t.get("type"))).findFirst().orElseThrow();
        Map<String, Object> flashcards = tasks.stream().filter(t -> "REVIEW_FLASHCARDS".equals(t.get("type"))).findFirst().orElseThrow();

        assertEquals(2, read.get("targetCount"));
        assertEquals(5, questions.get("targetCount")); // ajustado ao disponivel (5)
        assertEquals(1, exercise.get("targetCount"));
        assertEquals(3, flashcards.get("targetCount"));
        assertEquals(5L, ((Map<?, ?>) result.get("plan")).get("nodeId"));
        assertTrue(((Map<?, ?>) result.get("planProgress")).containsKey("percent"));
    }

    @Test
    void refresh_autoCompletesNodeAndPlanWhenAllTasksDone() {
        StudyPlan plan = new StudyPlan();
        plan.setId(2L);
        plan.setPlanDate(LocalDate.now());
        plan.setRoadmapSlug("backend");
        plan.setNodeId(5L);
        plan.setStatus("ACTIVE");
        when(planRepository.findById(2L)).thenReturn(Optional.of(plan));
        when(roadmapService.progress("backend")).thenReturn(progress());
        when(attemptRepository.countSinceAndTopic(any(), anyLong())).thenReturn(10L);
        when(attemptRepository.countCorrectSinceAndTopic(any(), anyLong())).thenReturn(8L);

        savedTasks.clear();
        savedTasks.add(doneTask(plan, StudyPlanTask.TYPE_READ_CONTENT, 2, 100L));
        savedTasks.add(doneTask(plan, StudyPlanTask.TYPE_ANSWER_QUESTIONS, 5, null));
        savedTasks.add(doneTask(plan, StudyPlanTask.TYPE_DO_EXERCISE, 1, null));
        savedTasks.add(doneTask(plan, StudyPlanTask.TYPE_REVIEW_FLASHCARDS, 3, null));
        savedTasks.add(doneTask(plan, StudyPlanTask.TYPE_COMPLETE_NODE, 1, null));

        Map<String, Object> result = service.refresh(2L);

        assertEquals("DONE", node.getStatus());
        assertEquals("DONE", plan.getStatus());
        assertEquals("DONE", ((Map<?, ?>) result.get("plan")).get("status"));
        assertEquals(100.0, ((Map<?, ?>) result.get("planProgress")).get("percent"));
    }

    private StudyPlanTask doneTask(StudyPlan plan, String type, int target, Long summaryId) {
        StudyPlanTask t = new StudyPlanTask();
        t.setPlan(plan);
        t.setType(type);
        t.setTargetCount(target);
        t.setProgressCount(target);
        t.setStatus(StudyPlanTask.STATUS_DONE);
        t.setSummaryId(summaryId);
        t.setTopicId(7L);
        return t;
    }

    private StudyPlanTask doneTaskWithScore(StudyPlan plan, String type, int target, Long summaryId, int minScore) {
        StudyPlanTask t = doneTask(plan, type, target, summaryId);
        t.setMinScore(minScore);
        return t;
    }

    private StudyPlan planForQuizGate(long id) {
        StudyPlan plan = new StudyPlan();
        plan.setId(id);
        plan.setPlanDate(LocalDate.now());
        plan.setRoadmapSlug("backend");
        plan.setNodeId(5L);
        plan.setStatus("ACTIVE");
        when(planRepository.findById(id)).thenReturn(Optional.of(plan));
        when(roadmapService.progress("backend")).thenReturn(progress());
        savedTasks.clear();
        savedTasks.add(doneTask(plan, StudyPlanTask.TYPE_READ_CONTENT, 2, 100L));
        savedTasks.add(doneTaskWithScore(plan, StudyPlanTask.TYPE_ANSWER_QUESTIONS, 5, null, 70));
        savedTasks.add(doneTask(plan, StudyPlanTask.TYPE_DO_EXERCISE, 1, null));
        savedTasks.add(doneTask(plan, StudyPlanTask.TYPE_REVIEW_FLASHCARDS, 3, null));
        savedTasks.add(doneTask(plan, StudyPlanTask.TYPE_COMPLETE_NODE, 1, null));
        return plan;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> criteriaOf(Map<String, Object> payload) {
        return (Map<String, Object>) payload.get("criteria");
    }

    @Test
    void today_exposesQuizMinScoreCriteriaAndNodePack() {
        when(planRepository.findFirstByPlanDateAndRoadmapSlugOrderByIdDesc(LocalDate.now(), "backend")).thenReturn(Optional.empty());
        when(roadmapService.nextRecommended("backend")).thenReturn(nextNode());
        when(roadmapService.progress("backend")).thenReturn(progress());
        when(attemptRepository.countSinceAndTopic(any(), anyLong())).thenReturn(10L);
        when(attemptRepository.countCorrectSinceAndTopic(any(), anyLong())).thenReturn(7L);

        Map<String, Object> result = service.today("backend");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tasks = (List<Map<String, Object>>) result.get("tasks");
        Map<String, Object> questions = tasks.stream()
                .filter(t -> "ANSWER_QUESTIONS".equals(t.get("type"))).findFirst().orElseThrow();
        assertEquals(70, questions.get("minScore"));

        Map<String, Object> criteria = criteriaOf(result);
        assertEquals(70, criteria.get("minQuizScore"));
        assertEquals(10L, criteria.get("quizAttempts"));
        assertEquals(7L, criteria.get("quizCorrect"));
        assertEquals(70, criteria.get("quizAccuracyPercent"));
        assertEquals(true, criteria.get("quizMet"));
        assertEquals(5, criteria.get("quizRequired"));

        @SuppressWarnings("unchecked")
        Map<String, Object> pack = (Map<String, Object>) result.get("pack");
        assertEquals(5, pack.get("questions"));
        assertEquals(1, pack.get("exercises"));
        assertEquals(3, pack.get("flashcardsDue"));
        assertTrue(pack.containsKey("flashcards"));
    }

    @Test
    void refresh_blocksNodeCompletionWhenQuizAccuracyBelowThreshold() {
        StudyPlan plan = planForQuizGate(4L);
        when(attemptRepository.countSinceAndTopic(any(), anyLong())).thenReturn(10L);
        when(attemptRepository.countCorrectSinceAndTopic(any(), anyLong())).thenReturn(6L);

        Map<String, Object> result = service.refresh(4L);

        assertEquals("IN_PROGRESS", node.getStatus());
        assertEquals("ACTIVE", plan.getStatus());
        Map<String, Object> criteria = criteriaOf(result);
        assertEquals(60, criteria.get("quizAccuracyPercent"));
        assertEquals(false, criteria.get("quizMet"));
    }

    @Test
    void refresh_allowsNodeCompletionWhenQuizAccuracyMeetsThreshold() {
        StudyPlan plan = planForQuizGate(6L);
        when(attemptRepository.countSinceAndTopic(any(), anyLong())).thenReturn(10L);
        when(attemptRepository.countCorrectSinceAndTopic(any(), anyLong())).thenReturn(8L);

        Map<String, Object> result = service.refresh(6L);

        assertEquals("DONE", node.getStatus());
        assertEquals("DONE", plan.getStatus());
        Map<String, Object> criteria = criteriaOf(result);
        assertEquals(80, criteria.get("quizAccuracyPercent"));
        assertEquals(true, criteria.get("quizMet"));
    }

    @Test
    void adjustTaskProgress_clampsWithinTarget() {
        StudyPlan plan = new StudyPlan();
        plan.setId(3L);
        plan.setRoadmapSlug("backend");
        StudyPlanTask task = new StudyPlanTask();
        task.setId(50L);
        task.setPlan(plan);
        task.setType(StudyPlanTask.TYPE_READ_CONTENT);
        task.setTargetCount(2);
        task.setProgressCount(2);
        task.setStatus(StudyPlanTask.STATUS_DONE);
        when(taskRepository.findById(50L)).thenReturn(Optional.of(task));

        Map<String, Object> result = service.adjustTaskProgress(50L, 5);

        assertEquals(2, task.getProgressCount());
        assertEquals("DONE", result.get("status"));
    }
}
