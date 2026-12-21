package org.example.controller;

import org.example.entity.Exercise;
import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.example.repository.ExerciseRepository;
import org.example.repository.FlashcardRepository;
import org.example.repository.QuestionRepository;
import org.example.repository.RoadmapNodeRepository;
import org.example.repository.RoadmapRepository;
import org.example.repository.SummaryRepository;
import org.example.repository.TopicRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.text.Normalizer;
import java.util.*;

/**
 * Busca avulsa unificada. Mantem as chaves antigas (topics/summaries/nodes) para
 * compatibilidade e adiciona questions/flashcards/exercises com filtros por tipo,
 * topico, roadmap e dificuldade (Etapa K5).
 */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    private static final Set<String> VALID_TYPES = Set.of(
            "topic", "summary", "question", "flashcard", "exercise", "node");
    private static final String DEFAULT_LIMIT = "15";
    private static final int MAX_LIMIT = 50;

    private final TopicRepository topicRepository;
    private final SummaryRepository summaryRepository;
    private final RoadmapNodeRepository nodeRepository;
    private final RoadmapRepository roadmapRepository;
    private final QuestionRepository questionRepository;
    private final FlashcardRepository flashcardRepository;
    private final ExerciseRepository exerciseRepository;

    public SearchController(TopicRepository topicRepository,
                            SummaryRepository summaryRepository,
                            RoadmapNodeRepository nodeRepository,
                            RoadmapRepository roadmapRepository,
                            QuestionRepository questionRepository,
                            FlashcardRepository flashcardRepository,
                            ExerciseRepository exerciseRepository) {
        this.topicRepository = topicRepository;
        this.summaryRepository = summaryRepository;
        this.nodeRepository = nodeRepository;
        this.roadmapRepository = roadmapRepository;
        this.questionRepository = questionRepository;
        this.flashcardRepository = flashcardRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @GetMapping
    public Map<String, Object> search(@RequestParam(name = "q", defaultValue = "") String q,
                                      @RequestParam(name = "type", required = false) String type,
                                      @RequestParam(name = "topicId", required = false) Long topicId,
                                      @RequestParam(name = "roadmapSlug", required = false) String roadmapSlug,
                                      @RequestParam(name = "difficulty", required = false) String difficulty,
                                      @RequestParam(name = "limit", defaultValue = DEFAULT_LIMIT) int limit) {
        String query = normalize(q);
        String normalizedType = type == null || type.isBlank() ? null : type.trim().toLowerCase(Locale.ROOT);
        if (normalizedType != null && !VALID_TYPES.contains(normalizedType)) normalizedType = null;
        String normalizedDifficulty = difficulty == null || difficulty.isBlank()
                ? null : difficulty.trim().toUpperCase(Locale.ROOT);
        String normalizedSlug = roadmapSlug == null || roadmapSlug.isBlank()
                ? null : roadmapSlug.trim().toLowerCase(Locale.ROOT);
        int effectiveLimit = Math.max(1, Math.min(limit, MAX_LIMIT));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("query", q);
        out.put("type", normalizedType);
        out.put("topicId", topicId);
        out.put("roadmapSlug", normalizedSlug);
        out.put("difficulty", normalizedDifficulty);
        out.put("limit", effectiveLimit);

        if (query.length() < 2) {
            empty(out);
            return out;
        }

        List<Map<String, Object>> topics = new ArrayList<>();
        if (matches(normalizedType, "topic")) {
            for (Topic t : topicRepository.findAll()) {
                if (topicId != null && !topicId.equals(t.getId())) continue;
                String hay = normalize((t.getName() == null ? "" : t.getName()) + " "
                        + (t.getDescription() == null ? "" : t.getDescription()));
                if (hay.contains(query)) topics.add(topicToMap(t));
                if (topics.size() >= effectiveLimit) break;
            }
        }

        List<Map<String, Object>> summaries = new ArrayList<>();
        if (matches(normalizedType, "summary")) {
            for (Summary s : summaryRepository.findAll()) {
                if (!matchesTopic(topicId, s.getTopic() == null ? null : s.getTopic().getId())) continue;
                String hay = normalize((s.getTitle() == null ? "" : s.getTitle()) + " "
                        + (s.getContent() == null ? "" : s.getContent()));
                if (hay.contains(query)) summaries.add(summaryToMap(s));
                if (summaries.size() >= effectiveLimit) break;
            }
        }

        List<Map<String, Object>> nodes = new ArrayList<>();
        if (matches(normalizedType, "node")) {
            Map<Long, String> roadmapSlugs = new HashMap<>();
            roadmapRepository.findAll().forEach(r -> roadmapSlugs.put(r.getId(), r.getSlug()));
            for (RoadmapNode n : nodeRepository.findAll()) {
                if (!matchesTopic(topicId, n.getTopic() == null ? null : n.getTopic().getId())) continue;
                String slug = n.getRoadmap() == null ? null : roadmapSlugs.get(n.getRoadmap().getId());
                if (normalizedSlug != null && (slug == null || !slug.equalsIgnoreCase(normalizedSlug))) continue;
                String hay = normalize((n.getTitle() == null ? "" : n.getTitle()) + " "
                        + (n.getDescription() == null ? "" : n.getDescription()));
                if (hay.contains(query)) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", n.getId());
                    m.put("title", n.getTitle());
                    m.put("kind", n.getKind());
                    m.put("roadmapSlug", slug);
                    m.put("summaryId", n.getSummary() == null ? null : n.getSummary().getId());
                    m.put("docsUrl", n.getDocsUrl());
                    m.put("topicId", n.getTopic() == null ? null : n.getTopic().getId());
                    nodes.add(m);
                }
                if (nodes.size() >= effectiveLimit) break;
            }
        }

        List<Map<String, Object>> questions = new ArrayList<>();
        if (matches(normalizedType, "question")) {
            for (Question question : questionRepository.findAll()) {
                if (!matchesTopic(topicId, question.getTopic() == null ? null : question.getTopic().getId())) continue;
                if (!matchesDifficulty(normalizedDifficulty, question.getDifficulty())) continue;
                String hay = normalize((question.getText() == null ? "" : question.getText()) + " "
                        + (question.getExplanation() == null ? "" : question.getExplanation()) + " "
                        + (question.getCategory() == null ? "" : question.getCategory()));
                if (hay.contains(query)) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", question.getId());
                    m.put("text", question.getText());
                    m.put("topicId", question.getTopic() == null ? null : question.getTopic().getId());
                    m.put("topicName", question.getTopic() == null ? null : question.getTopic().getName());
                    m.put("difficulty", question.getDifficulty());
                    questions.add(m);
                }
                if (questions.size() >= effectiveLimit) break;
            }
        }

        List<Map<String, Object>> flashcards = new ArrayList<>();
        if (matches(normalizedType, "flashcard")) {
            for (Flashcard f : flashcardRepository.findAll()) {
                if (!matchesTopic(topicId, f.getTopic() == null ? null : f.getTopic().getId())) continue;
                if (!matchesDifficulty(normalizedDifficulty, f.getDifficulty())) continue;
                String hay = normalize((f.getFront() == null ? "" : f.getFront()) + " "
                        + (f.getBack() == null ? "" : f.getBack()));
                if (hay.contains(query)) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", f.getId());
                    m.put("front", f.getFront());
                    m.put("back", f.getBack());
                    m.put("topicId", f.getTopic() == null ? null : f.getTopic().getId());
                    m.put("topicName", f.getTopic() == null ? null : f.getTopic().getName());
                    m.put("difficulty", f.getDifficulty());
                    flashcards.add(m);
                }
                if (flashcards.size() >= effectiveLimit) break;
            }
        }

        List<Map<String, Object>> exercises = new ArrayList<>();
        if (matches(normalizedType, "exercise")) {
            for (Exercise e : exerciseRepository.findAll()) {
                if (!matchesTopic(topicId, e.getTopic() == null ? null : e.getTopic().getId())) continue;
                if (!matchesDifficulty(normalizedDifficulty, e.getDifficulty())) continue;
                String hay = normalize((e.getTitle() == null ? "" : e.getTitle()) + " "
                        + (e.getDescription() == null ? "" : e.getDescription()));
                if (hay.contains(query)) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", e.getId());
                    m.put("title", e.getTitle());
                    m.put("description", e.getDescription());
                    m.put("topicId", e.getTopic() == null ? null : e.getTopic().getId());
                    m.put("topicName", e.getTopic() == null ? null : e.getTopic().getName());
                    m.put("difficulty", e.getDifficulty());
                    exercises.add(m);
                }
                if (exercises.size() >= effectiveLimit) break;
            }
        }

        out.put("topics", topics);
        out.put("summaries", summaries);
        out.put("nodes", nodes);
        out.put("questions", questions);
        out.put("flashcards", flashcards);
        out.put("exercises", exercises);
        out.put("hasMore", topics.size() >= effectiveLimit
                || summaries.size() >= effectiveLimit
                || nodes.size() >= effectiveLimit
                || questions.size() >= effectiveLimit
                || flashcards.size() >= effectiveLimit
                || exercises.size() >= effectiveLimit);
        return out;
    }

    private static void empty(Map<String, Object> out) {
        out.put("topics", List.of());
        out.put("summaries", List.of());
        out.put("nodes", List.of());
        out.put("questions", List.of());
        out.put("flashcards", List.of());
        out.put("exercises", List.of());
        out.put("hasMore", false);
    }

    /** Remove acentos e normaliza caixa para busca pt-BR (ex.: "questoes" encontra "Questões"). */
    private static String normalize(String s) {
        if (s == null) return "";
        String decomposed = Normalizer.normalize(s, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .trim().toLowerCase(Locale.ROOT);
    }

    private static boolean matches(String filter, String type) {
        return filter == null || filter.equals(type);
    }

    private static boolean matchesTopic(Long filter, Long value) {
        return filter == null || filter.equals(value);
    }

    private static boolean matchesDifficulty(String filter, String value) {
        if (filter == null) return true;
        return value != null && filter.equals(value.trim().toUpperCase(Locale.ROOT));
    }

    private static Map<String, Object> topicToMap(Topic t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("name", t.getName());
        m.put("description", t.getDescription());
        return m;
    }

    private static Map<String, Object> summaryToMap(Summary s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("title", s.getTitle());
        m.put("topicId", s.getTopic() == null ? null : s.getTopic().getId());
        m.put("topicName", s.getTopic() == null ? null : s.getTopic().getName());
        m.put("sourceUrl", s.getSourceUrl());
        return m;
    }
}
