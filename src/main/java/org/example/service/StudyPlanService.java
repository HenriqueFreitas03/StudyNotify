package org.example.service;

import org.example.dto.RoadmapGraph;
import org.example.dto.RoadmapProgress;
import org.example.entity.*;
import org.example.repository.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StudyPlanService {

    private final RoadmapService roadmapService;
    private final StudyGoalService goalService;
    private final StudySessionRepository sessionRepository;
    private final SummaryRepository summaryRepository;
    private final QuestionRepository questionRepository;
    private final FlashcardRepository flashcardRepository;
    private final ExerciseRepository exerciseRepository;
    private final RoadmapNodeRepository nodeRepository;

    public StudyPlanService(RoadmapService roadmapService,
                            StudyGoalService goalService,
                            StudySessionRepository sessionRepository,
                            SummaryRepository summaryRepository,
                            QuestionRepository questionRepository,
                            FlashcardRepository flashcardRepository,
                            ExerciseRepository exerciseRepository,
                            RoadmapNodeRepository nodeRepository) {
        this.roadmapService = roadmapService;
        this.goalService = goalService;
        this.sessionRepository = sessionRepository;
        this.summaryRepository = summaryRepository;
        this.questionRepository = questionRepository;
        this.flashcardRepository = flashcardRepository;
        this.exerciseRepository = exerciseRepository;
        this.nodeRepository = nodeRepository;
    }

    public Map<String, Object> today(String slug) {
        StudyGoal goal = goalService.get();
        String effectiveSlug = (slug == null || slug.isBlank()) ? goal.getRoadmapSlug() : slug.trim();
        if (effectiveSlug == null || effectiveSlug.isBlank()) effectiveSlug = "backend";

        RoadmapProgress progress;
        RoadmapGraph.Node next;
        try {
            progress = roadmapService.progress(effectiveSlug);
            next = roadmapService.nextRecommended(effectiveSlug);
        } catch (Exception e) {
            progress = null;
            next = null;
        }

        Map<String, Object> nextMap = next == null ? null : nodeToMap(next);
        Map<String, Object> summaryMap = null;
        List<Map<String, Object>> questions = List.of();
        List<Map<String, Object>> flashcards = List.of();
        List<Map<String, Object>> exercises = List.of();

        if (next != null) {
            summaryMap = resolveSummary(next);
            Long topicId = resolveTopicIdForNode(next);
            questions = pickQuestions(topicId, 3);
            flashcards = pickFlashcards(topicId, 5);
            exercises = pickExercises(topicId, 1);
        }

        Map<String, Object> stats = buildStats(effectiveSlug, progress);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("roadmapSlug", effectiveSlug);
        result.put("goal", goalToMap(goal));
        result.put("progress", progress == null ? null : progressToMap(progress));
        result.put("nextNode", nextMap);
        result.put("summary", summaryMap);
        result.put("questions", questions);
        result.put("flashcards", flashcards);
        result.put("exercises", exercises);
        result.put("stats", stats);
        return result;
    }

    private Map<String, Object> resolveSummary(RoadmapGraph.Node next) {
        Summary summary = null;
        if (next.summaryId() != null) {
            summary = summaryRepository.findById(next.summaryId()).orElse(null);
        }
        if (summary == null) {
            // fallback by title
            summary = summaryRepository.findFirstByTitleIgnoreCase(next.title()).orElse(null);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        if (summary != null) {
            m.put("id", summary.getId());
            m.put("title", summary.getTitle());
            m.put("content", summary.getContent());
            m.put("sourceUrl", summary.getSourceUrl());
            m.put("docsUrl", next.docsUrl() != null ? next.docsUrl() : summary.getSourceUrl());
        } else {
            m.put("id", null);
            m.put("title", next.title());
            m.put("content", "Conteudo em preparacao para este topico.");
            m.put("sourceUrl", null);
            m.put("docsUrl", next.docsUrl());
        }
        return m;
    }

    private Long resolveTopicIdForNode(RoadmapGraph.Node next) {
        // best-effort: find topic by summary title or node title
        String title = next.title();
        // try via summary
        Summary summary = next.summaryId() != null ? summaryRepository.findById(next.summaryId()).orElse(null) : null;
        if (summary != null && summary.getTopic() != null) return summary.getTopic().getId();
        return null;
    }

    private List<Map<String, Object>> pickQuestions(Long topicId, int limit) {
        List<Question> all = (topicId != null) ? questionRepository.findByTopicId(topicId) : questionRepository.findAll();
        if (all == null) return List.of();
        // prioritize wrong/unanswered not possible here without attempts join; keep simple deterministic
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
        List<Flashcard> all = flashcardRepository.findAll();
        if (all == null) return List.of();
        return all.stream()
                .filter(f -> topicId == null || (f.getTopic() != null && Objects.equals(f.getTopic().getId(), topicId)))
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
        List<Exercise> all = (topicId != null) ? exerciseRepository.findByTopicId(topicId) : exerciseRepository.findAll();
        if (all == null) return List.of();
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
        // allow streak to count from yesterday if today not studied yet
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

    private Map<String, Object> nodeToMap(RoadmapGraph.Node n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.id());
        m.put("title", n.title());
        m.put("description", n.description());
        m.put("summaryId", n.summaryId());
        m.put("docsUrl", n.docsUrl());
        m.put("status", n.status());
        return m;
    }
}
