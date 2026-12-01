package org.example.service;

import org.example.dto.ContentCoverage;
import org.example.dto.SummaryCompleteness;
import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ContentCoverageService {

    private final TopicService topicService;
    private final QuestionService questionService;
    private final FlashcardService flashcardService;
    private final SummaryService summaryService;
    private final ExerciseService exerciseService;

    @Value("${studynotify.content.min-questions:15}")
    private int minQuestions = 15;

    @Value("${studynotify.content.min-flashcards:10}")
    private int minFlashcards = 10;

    @Value("${studynotify.content.min-summaries:1}")
    private int minSummaries = 1;

    @Value("${studynotify.content.min-exercises:3}")
    private int minExercises = 3;

    public static final List<String> CCS_SECTIONS = List.of(
            "Visao geral", "Conceitos-chave", "Funcionamento interno", "Exemplo pratico",
            "Boas praticas", "Erros comuns", "Pontos-chave de revisao", "Referencias");

    public ContentCoverageService(TopicService topicService,
                                 QuestionService questionService,
                                 FlashcardService flashcardService,
                                 SummaryService summaryService) {
        this(topicService, questionService, flashcardService, summaryService, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public ContentCoverageService(TopicService topicService,
                                 QuestionService questionService,
                                 FlashcardService flashcardService,
                                 SummaryService summaryService,
                                 ExerciseService exerciseService) {
        this.topicService = topicService;
        this.questionService = questionService;
        this.flashcardService = flashcardService;
        this.summaryService = summaryService;
        this.exerciseService = exerciseService;
    }

    public List<ContentCoverage> coverage() {
        List<ContentCoverage> result = new ArrayList<>();
        List<Flashcard> allFlashcards = nullSafe(flashcardService.findAll());
        Map<Long, Long> flashcardsByTopic = new HashMap<>();
        for (Flashcard fcard : allFlashcards) {
            if (fcard.getTopic() != null && fcard.getTopic().getId() != null) {
                flashcardsByTopic.merge(fcard.getTopic().getId(), 1L, Long::sum);
            }
        }
        for (Topic t : nullSafe(topicService.findAll())) {
            long q = nullSafe(questionService.findAll(t.getId(), null)).size();
            long f = flashcardsByTopic.getOrDefault(t.getId(), 0L);
            long s = nullSafe(summaryService.findAll(t.getId())).size();
            long e = exerciseService == null ? 0L : nullSafe(exerciseService.findAll(t.getId(), null)).size();

            List<String> reasons = new ArrayList<>();
            int gapScore = 0;
            if (q < minQuestions) { reasons.add("questões<" + minQuestions); gapScore++; }
            if (f < minFlashcards) { reasons.add("flashcards<" + minFlashcards); gapScore++; }
            if (s < minSummaries) { reasons.add("resumos<" + minSummaries); gapScore++; }
            if (e < minExercises) { reasons.add("exercícios<" + minExercises); gapScore++; }

            boolean gap = gapScore > 0;
            String gapReasons = String.join(", ", reasons);
            result.add(new ContentCoverage(t.getId(), t.getName(), q, f, s, e, gap, gapReasons));
        }
        result.sort(Comparator
                .comparingInt((ContentCoverage c) -> gapScore(c)).reversed()
                .thenComparingLong(c -> c.questions() + c.flashcards() + c.summaries() + c.exercises()));
        return result;
    }

    private int gapScore(ContentCoverage c) {
        int score = 0;
        if (c.questions() < minQuestions) score++;
        if (c.flashcards() < minFlashcards) score++;
        if (c.summaries() < minSummaries) score++;
        if (c.exercises() < minExercises) score++;
        return score;
    }

    public List<ContentCoverage> topGaps(int n) {
        List<ContentCoverage> sorted = coverage();
        int limit = Math.max(0, Math.min(n, sorted.size()));
        return new ArrayList<>(sorted.subList(0, limit));
    }

    public List<SummaryCompleteness> summaryCompleteness() {
        List<SummaryCompleteness> result = new ArrayList<>();
        for (Summary s : nullSafe(summaryService.findAll())) {
            String content = s.getContent() == null ? "" : s.getContent();
            int sections = countSections(content);
            List<String> missing = missingSections(content);
            boolean complete = sections >= 7 || (content.length() >= 1500 && missing.size() <= 4);
            Long topicId = s.getTopic() == null ? null : s.getTopic().getId();
            String topicName = s.getTopic() == null ? "Geral" : s.getTopic().getName();
            result.add(new SummaryCompleteness(s.getId(), topicId, topicName, s.getTitle(),
                    sections, content.length(), complete, missing));
        }
        result.sort(Comparator.comparing((SummaryCompleteness c) -> c.complete())
                .thenComparingInt(SummaryCompleteness::sections));
        return result;
    }

    public static int countSections(String content) {
        if (content == null) return 0;
        int count = 0;
        for (String line : content.split("\\r?\\n")) {
            if (line.trim().startsWith("## ")) count++;
        }
        return count;
    }

    public static List<String> missingSections(String content) {
        String lower = content == null ? "" : content.toLowerCase(Locale.ROOT);
        return CCS_SECTIONS.stream()
                .filter(sec -> !lower.contains(sec.toLowerCase(Locale.ROOT)))
                .collect(Collectors.toList());
    }

    private static <T> List<T> nullSafe(List<T> list) {
        return list == null ? List.of() : list;
    }
}