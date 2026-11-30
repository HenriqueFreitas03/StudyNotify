package org.example.dto;

public record ContentCoverage(
        Long topicId,
        String topicName,
        long questions,
        long flashcards,
        long summaries,
        long exercises,
        boolean gap,
        String gapReasons
) {
}
