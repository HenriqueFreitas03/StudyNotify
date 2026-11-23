package org.example.service;

import org.example.entity.Document;
import org.example.entity.FeedItem;
import org.example.entity.QuestionDraft;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.example.repository.DocumentRepository;
import org.example.repository.FeedItemRepository;
import org.example.repository.SummaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class TopicBootstrapService {

    private final TopicService topicService;
    private final SummaryService summaryService;
    private final SummaryRepository summaryRepository;
    private final FeedItemRepository feedItemRepository;
    private final DocumentRepository documentRepository;
    private final QuestionDraftService draftService;
    private final ArticleExtractorService articleExtractor;

    public TopicBootstrapService(TopicService topicService,
                                 SummaryService summaryService,
                                 SummaryRepository summaryRepository,
                                 FeedItemRepository feedItemRepository,
                                 DocumentRepository documentRepository,
                                 QuestionDraftService draftService,
                                 ArticleExtractorService articleExtractor) {
        this.topicService = topicService;
        this.summaryService = summaryService;
        this.summaryRepository = summaryRepository;
        this.feedItemRepository = feedItemRepository;
        this.documentRepository = documentRepository;
        this.draftService = draftService;
        this.articleExtractor = articleExtractor;
    }

    @Transactional
    public List<QuestionDraft> bootstrap(Long topicId, String url) {
        Topic topic = topicService.findById(topicId);
        List<QuestionDraft> created = new ArrayList<>();
        List<QuestionDraft> existing = draftService.findAll(topicId, null);
        java.util.Set<String> existingTexts = existing.stream()
                .map(QuestionDraft::getText).collect(java.util.stream.Collectors.toSet());

        // from existing summaries
        for (Summary s : summaryRepository.findByTopicId(topicId)) {
            String t = "Explique: " + s.getTitle();
            if (existingTexts.contains(t)) continue;
            created.add(makeDraftFromSummary(s));
            existingTexts.add(t);
        }

        // from feed items
        for (FeedItem fi : feedItemRepository.findByTopicId(topicId)) {
            String title = fi.getTitle() == null ? "Feed item" : fi.getTitle();
            String t = "Pergunta sobre: " + title;
            if (existingTexts.contains(t)) continue;
            String c = fi.getContent() == null ? "" : fi.getContent();
            created.add(draftService.create(
                    t,
                    List.of("Alternativa A", "Alternativa B", "Alternativa C", "Alternativa D"),
                    0,
                    c.length() > 2000 ? c.substring(0, 2000) : c,
                    "Feed",
                    topicId,
                    "DRAFT"));
            existingTexts.add(t);
        }

        // from documents
        for (Document d : documentRepository.findByTopicId(topicId)) {
            String name = d.getFilename() == null ? "Documento" : d.getFilename();
            String t = "Pergunta sobre documento: " + name;
            if (existingTexts.contains(t)) continue;
            String text = d.getExtractedText() == null ? "" : d.getExtractedText();
            created.add(draftService.create(
                    t,
                    List.of("Alternativa A", "Alternativa B", "Alternativa C", "Alternativa D"),
                    0,
                    text.length() > 2000 ? text.substring(0, 2000) : text,
                    "Document",
                    topicId,
                    "DRAFT"));
            existingTexts.add(t);
        }

        if (url != null && !url.isBlank()) {
            try {
                String text = articleExtractor.extract(url.trim());
                String title = "Conteudo: " + topic.getName();
                String t = "Explique: " + title;
                if (!existingTexts.contains(t)) {
                    boolean summaryExists = summaryRepository.findByTopicId(topicId).stream()
                            .anyMatch(s -> s.getTitle() != null && s.getTitle().equalsIgnoreCase(title));
                    Summary s;
                    if (summaryExists) {
                        s = summaryRepository.findByTopicId(topicId).stream()
                                .filter(ss -> ss.getTitle() != null && ss.getTitle().equalsIgnoreCase(title))
                                .findFirst().orElse(null);
                    } else {
                        s = summaryService.create(title, text, topicId);
                    }
                    if (s != null) {
                        created.add(makeDraftFromSummary(s));
                        existingTexts.add(t);
                    }
                }
            } catch (Exception ignored) {
            }
        }

        if (created.isEmpty() && existing.isEmpty()) {
            created.add(draftService.create(
                    "Pergunta inicial sobre " + topic.getName(),
                    List.of("Alternativa A", "Alternativa B", "Alternativa C", "Alternativa D"),
                    0,
                    "Rascunho gerado automaticamente para " + topic.getName(),
                    "Bootstrap",
                    topicId,
                    "DRAFT"));
        }

        if (created.isEmpty()) {
            return existing;
        }
        return created;
    }

    private QuestionDraft makeDraftFromSummary(Summary s) {
        String content = s.getContent() == null ? "" : s.getContent();
        return draftService.create(
                "Explique: " + (s.getTitle() == null ? "Conteudo" : s.getTitle()),
                List.of("Alternativa A", "Alternativa B", "Alternativa C", "Alternativa D"),
                0,
                content.length() > 2000 ? content.substring(0, 2000) : content,
                "Summary",
                s.getTopic() == null ? null : s.getTopic().getId(),
                "DRAFT");
    }
}
