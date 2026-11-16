package org.example.dto;

public record DashboardSummary(
        String profileName,
        long topicsCount,
        long checklistTotal,
        long checklistCompleted,
        long questionsAnswered,
        long correctAnswers,
        double accuracyPercent,
        long studyTimeMinutes
) {
}
