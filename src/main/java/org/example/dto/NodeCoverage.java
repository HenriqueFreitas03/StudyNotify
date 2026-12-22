package org.example.dto;

import java.util.List;

/**
 * Cobertura de conteudo por no do roadmap: resumo CCS + questoes + flashcards + exercicios + docsUrl.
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
        String docsUrl,
        boolean hasDocsUrl,
        boolean complete,
        List<String> missing,
        String contentStatus,
        long realQuestions,
        long realFlashcards,
        long realExercises
) {
    public boolean isReady() {
        return "READY".equals(contentStatus);
    }
}
