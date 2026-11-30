package org.example.service;

import org.example.entity.Flashcard;
import org.example.entity.Summary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class IngestionTransformationService {

    private final SummaryService summaryService;
    private final FlashcardService flashcardService;

    @Value("${studynotify.ingestion.flashcards-per-source:3}")
    private int flashcardsPerSource = 3;

    public IngestionTransformationService(SummaryService summaryService,
                                          FlashcardService flashcardService) {
        this.summaryService = summaryService;
        this.flashcardService = flashcardService;
    }

    public record TransformationResult(Long summaryId, int flashcardsCreated, String status) { }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public TransformationResult transform(String title, String content, Long topicId, String sourceUrl) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("content is required");
        }
        Summary summary = summaryService.upsertByUrl(title, content, topicId, sourceUrl, "INGESTED");
        int created = createFlashcards(summary, content, sourceUrl, topicId);
        Summary summarized = summaryService.updateStatus(summary.getId(), "SUMMARIZED");
        return new TransformationResult(summarized.getId(), created, summarized.getProcessingStatus());
    }

    @Transactional
    public Summary review(Long summaryId) {
        return summaryService.updateStatus(summaryId, "REVIEWED");
    }

    public List<Summary> findSummaries(String status) {
        return summaryService.findByStatus(status);
    }

    private int createFlashcards(Summary summary, String content, String sourceUrl, Long topicId) {
        Set<String> existing = new HashSet<>();
        List<Flashcard> cards = topicId == null ? flashcardService.findAll() : flashcardService.findAll(topicId);
        if (cards != null) {
            cards.stream().map(Flashcard::getFront)
                    .filter(java.util.Objects::nonNull)
                    .forEach(f -> existing.add(f.trim().toLowerCase()));
        }

        List<String> cueCards = buildCues(content, summary.getTitle());
        int limit = Math.max(0, flashcardsPerSource);
        int created = 0;
        for (String cue : cueCards) {
            if (created >= limit) break;
            String front = "Complete: " + cue;
            if (!existing.add(front.toLowerCase())) continue;
            String back = cue.endsWith("...") ? sentenceFor(cue, content) : cue;
            flashcardService.create(front, back, "MEDIUM", tags(sourceUrl), topicId);
            created++;
        }
        return created;
    }

    private List<String> buildCues(String content, String title) {
        List<String> cues = new ArrayList<>();
        List<String> sentences = Arrays.stream(content.split("(?<=[.!?])\\s+|\\n+"))
                .map(String::trim)
                .filter(s -> s.length() >= 50 && s.length() <= 400)
                .distinct()
                .toList();
        for (String sentence : sentences) {
            String[] words = sentence.split("\\s+");
            int count = Math.min(8, words.length);
            cues.add(String.join(" ", Arrays.copyOf(words, count)) + " ...");
            if (cues.size() >= 20) break;
        }
        if (cues.isEmpty()) {
            String fallback = (title == null || title.isBlank()) ? content.trim() : title.trim();
            cues.add(fallback.length() > 100 ? fallback.substring(0, 100) + " ..." : fallback);
        }
        return cues;
    }

    private String sentenceFor(String cue, String content) {
        String prefix = cue.replace(" ...", "");
        return Arrays.stream(content.split("(?<=[.!?])\\s+|\\n+"))
                .map(String::trim)
                .filter(s -> s.startsWith(prefix))
                .findFirst()
                .orElse(prefix);
    }

    private List<String> tags(String sourceUrl) {
        List<String> tags = new ArrayList<>(List.of("ingestão", "transformação"));
        if (sourceUrl != null && !sourceUrl.isBlank()) {
            try {
                String host = new URI(sourceUrl.trim()).getHost();
                if (host != null && !host.isBlank()) tags.add(host);
            } catch (Exception ignored) {
                // fonte sem host valido: mantém apenas as tags basicas
            }
        }
        return List.copyOf(tags);
    }
}
