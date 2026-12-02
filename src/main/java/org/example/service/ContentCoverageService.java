package org.example.service;

import org.example.dto.ContentCoverage;
import org.example.dto.SummaryCompleteness;
import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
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

    @Transactional(readOnly = true)
    public List<SummaryCompleteness> summaryCompleteness() {
        List<SummaryCompleteness> result = new ArrayList<>();
        for (Summary s : nullSafe(summaryService.findAll())) {
            String content = s.getContent() == null ? "" : s.getContent();
            List<String> missing = missingSectionHeaders(content);
            int sections = CCS_SECTIONS.size() - missing.size();
            boolean complete = missing.isEmpty();
            Long topicId = s.getTopic() == null ? null : s.getTopic().getId();
            String topicName = s.getTopic() == null ? "Geral" : s.getTopic().getName();
            result.add(new SummaryCompleteness(s.getId(), topicId, topicName, s.getTitle(),
                    sections, content.length(), complete, missing));
        }
        result.sort(Comparator.comparing((SummaryCompleteness c) -> c.complete())
                .thenComparingInt(SummaryCompleteness::sections));
        return result;
    }

    /**
     * Um sumario e CCS-completo quando possui as 8 secoes CCS como cabecalhos "## ".
     * A comparacao ignora acentos/caixa e aceita titulos com sufixo (ex.: "Erros comuns / trade-offs").
     */
    public static boolean isComplete(String content) {
        return missingSectionHeaders(content).isEmpty();
    }

    public static int countSections(String content) {
        if (content == null) return 0;
        int count = 0;
        for (String line : content.split("\\r?\\n")) {
            if (line.trim().startsWith("## ")) count++;
        }
        return count;
    }

    /**
     * Secoes CCS ausentes considerando o texto inteiro (heuristica de completude).
     * A comparacao ignora acentos e caixa para tolerar variacoes de escrita.
     */
    public static List<String> missingSections(String content) {
        String normalized = normalize(content);
        return CCS_SECTIONS.stream()
                .filter(sec -> !normalized.contains(normalize(sec)))
                .collect(Collectors.toList());
    }

    /**
     * Secoes CCS que ainda nao possuem um cabecalho "## <secao>".
     * Usada pelo enriquecimento para acrescentar apenas secoes realmente ausentes.
     */
    public static List<String> missingSectionHeaders(String content) {
        Set<String> headers = new HashSet<>();
        if (content != null) {
            for (String line : content.split("\\r?\\n")) {
                String trimmed = line.trim();
                if (trimmed.startsWith("## ")) {
                    headers.add(normalize(trimmed.substring(3)));
                }
            }
        }
        return CCS_SECTIONS.stream()
                .filter(sec -> headers.stream().noneMatch(h -> headerMatches(h, sec)))
                .collect(Collectors.toList());
    }

    private static boolean headerMatches(String header, String section) {
        String normalizedSection = normalize(section);
        return header.equals(normalizedSection)
                || header.startsWith(normalizedSection + " ")
                || header.startsWith(normalizedSection + ":")
                || header.startsWith(normalizedSection + "/")
                || header.startsWith(normalizedSection + " -");
    }

    private static String normalize(String value) {
        if (value == null) return "";
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "").trim().toLowerCase(Locale.ROOT);
    }

    private static <T> List<T> nullSafe(List<T> list) {
        return list == null ? List.of() : list;
    }
}