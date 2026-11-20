package org.example.dto;

public record TopicMetrics(
        Long topicId,
        String topicName,
        long totalQuestions,
        long answeredQuestions,
        long correctAnswers,
        double accuracyPercent
) {
}
