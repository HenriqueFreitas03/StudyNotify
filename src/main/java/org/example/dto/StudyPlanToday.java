package org.example.dto;

import java.util.List;
import java.util.Map;

public record StudyPlanToday(
        String roadmapSlug,
        Map<String, Object> goal,
        Map<String, Object> progress,
        Map<String, Object> nextNode,
        Map<String, Object> summary,
        List<Map<String, Object>> questions,
        List<Map<String, Object>> flashcards,
        List<Map<String, Object>> exercises,
        Map<String, Object> stats
) {}
