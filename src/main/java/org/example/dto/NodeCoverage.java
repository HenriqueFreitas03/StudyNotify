package org.example.dto;

import java.util.List;

/**
 * Cobertura de conteudo por no do roadmap: resumo CCS + questoes + flashcards + exercicios.
 */
public record NodeCoverage(
        Long nodeId,
        String roadmapSlug,
        String nodeTitle,
        Long topicId,
        String topicName,
        Long summaryId,
        boolean summaryComplete,
        long questions,
        long flashcards,
        long exercises,
        boolean complete,
        List<String> missing
) {
}
