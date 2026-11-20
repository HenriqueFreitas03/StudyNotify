package org.example.dto;

import java.util.List;

public record QuestionMetrics(
        long totalQuestions,
        long answeredQuestions,
        long correctAnswers,
        double accuracyPercent,
        List<TopicMetrics> byTopic
) {
}
