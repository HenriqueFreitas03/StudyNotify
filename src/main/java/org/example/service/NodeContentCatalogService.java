package org.example.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Catalogo versionado, deterministico e offline de pacotes especificos por no TOPIC
 * (Etapa M2), e filtro unico de itens reais do no (Etapa M1).
 *
 * <p>Recursos JSON em {@code classpath*:content/nodes/*.json} sao carregados uma vez
 * na inicializacao. O seed e idempotente, nao apaga dados existentes e nunca
 * sobrescreve resumo substancial escrito pelo usuario.</p>
 */
@Service
@DependsOn({"topicService", "roadmapSeedService"})
public class NodeContentCatalogService {

    private static final Logger log = LoggerFactory.getLogger(NodeContentCatalogService.class);
    private static final String RESOURCE_PATTERN = "classpath*:content/nodes/*.json";

    public record QuestionSpec(String text, List<String> options, int correctIndex,
                               String explanation, String difficulty, String category) {}

    public record FlashcardSpec(String front, String back, String difficulty, String category) {}

    public record ExerciseSpec(String title, String description, String starterCode,
                               String solution, String difficulty, String category) {}

    public record NodePack(String title, String docsUrl, Map<String, String> sections,
                           List<QuestionSpec> questions, List<FlashcardSpec> flashcards,
                           List<ExerciseSpec> exercises) {}

    private final Map<String, NodePack> packs;
    private final QuestionRepository questionRepository;
    private final FlashcardRepository flashcardRepository;
    private final ExerciseRepository exerciseRepository;
    private final RoadmapNodeRepository nodeRepository;
    private final TopicService topicService;
    private final SummaryService summaryService;
    private final ContentSeedWriter writer;

    public NodeContentCatalogService(ObjectMapper objectMapper,
                                     QuestionRepository questionRepository,
                                     FlashcardRepository flashcardRepository,
                                     ExerciseRepository exerciseRepository,
                                     RoadmapNodeRepository nodeRepository,
                                     TopicService topicService,
                                     SummaryService summaryService,
                                     ContentSeedWriter writer) {
        this.questionRepository = questionRepository;
        this.flashcardRepository = flashcardRepository;
        this.exerciseRepository = exerciseRepository;
        this.nodeRepository = nodeRepository;
        this.topicService = topicService;
        this.summaryService = summaryService;
        this.writer = writer;
        this.packs = loadPacks(objectMapper);
    }

    /** Carrega apos os seeds de @PostConstruct e apos a reconciacao M3 (ordem 2). */
    @EventListener(ApplicationReadyEvent.class)
    @Order(2)
    public void seedOnStartup() {
        try {
            Map<String, Object> report = seedAll();
            log.info("Catalogo de nos: packs={}, nos={}, criados(q={}, f={}, e={}), resumosAtualizados={}, preservados={}",
                    packs.size(), report.get("nodes"), report.get("questionsCreated"),
                    report.get("flashcardsCreated"), report.get("exercisesCreated"),
                    report.get("summariesUpdated"), report.get("summariesPreserved"));
        } catch (Exception e) {
            log.warn("Falha ao aplicar catalogo de nos no startup: {}", e.getMessage(), e);
        }
    }

    // ---------------- leitura do catalogo ----------------

    public Map<String, NodePack> catalog() {
        return packs;
    }

    public NodePack packFor(String title) {
        if (title == null) return null;
        return packs.get(ContentReadiness.normalize(title));
    }

    public int packCount() {
        return packs.size();
    }

    private static Map<String, NodePack> loadPacks(ObjectMapper mapper) {
        Map<String, NodePack> result = new TreeMap<>();
        try {
            Resource[] resources = new PathMatchingResourcePatternResolver(
                    NodeContentCatalogService.class.getClassLoader()).getResources(RESOURCE_PATTERN);
            for (Resource resource : resources) {
                try (InputStream in = resource.getInputStream()) {
                    JsonNode root = mapper.readTree(in);
                    if (root == null || !root.isArray()) {
                        log.warn("Catalogo invalido (esperado array JSON): {}", resource.getFilename());
                        continue;
                    }
                    for (JsonNode node : root) {
                        NodePack pack = parsePack(node);
                        if (pack == null) continue;
                        String key = ContentReadiness.normalize(pack.title());
                        if (result.putIfAbsent(key, pack) != null) {
                            log.warn("Pacote duplicado no catalogo: {}", pack.title());
                        }
                    }
                }
            }
        } catch (IOException e) {
            log.warn("Falha ao carregar catalogo de nos: {}", e.getMessage(), e);
        }
        return Map.copyOf(result);
    }

    private static NodePack parsePack(JsonNode n) {
        String title = text(n, "title");
        if (title == null || title.isBlank()) return null;
        Map<String, String> sections = new LinkedHashMap<>();
        JsonNode s = n.get("sections");
        if (s != null && s.isObject()) {
            s.fields().forEachRemaining(e -> sections.put(e.getKey(), e.getValue().asText("")));
        }
        List<QuestionSpec> questions = new ArrayList<>();
        if (n.has("questions") && n.get("questions").isArray()) {
            for (JsonNode q : n.get("questions")) {
                List<String> options = new ArrayList<>();
                if (q.has("options") && q.get("options").isArray()) {
                    q.get("options").forEach(o -> options.add(o.asText("")));
                }
                questions.add(new QuestionSpec(text(q, "text"), List.copyOf(options),
                        q.has("correctIndex") ? q.get("correctIndex").asInt(-1) : -1,
                        text(q, "explanation"), text(q, "difficulty"), text(q, "category")));
            }
        }
        List<FlashcardSpec> flashcards = new ArrayList<>();
        if (n.has("flashcards") && n.get("flashcards").isArray()) {
            for (JsonNode f : n.get("flashcards")) {
                flashcards.add(new FlashcardSpec(text(f, "front"), text(f, "back"),
                        text(f, "difficulty"), text(f, "category")));
            }
        }
        List<ExerciseSpec> exercises = new ArrayList<>();
        if (n.has("exercises") && n.get("exercises").isArray()) {
            for (JsonNode e : n.get("exercises")) {
                exercises.add(new ExerciseSpec(text(e, "title"), text(e, "description"),
                        text(e, "starterCode"), text(e, "solution"),
                        text(e, "difficulty"), text(e, "category")));
            }
        }
        return new NodePack(title, text(n, "docsUrl"), Map.copyOf(sections),
                List.copyOf(questions), List.copyOf(flashcards), List.copyOf(exercises));
    }

    private static String text(JsonNode n, String field) {
        if (n == null || !n.has(field) || n.get(field).isNull()) return null;
        return n.get(field).asText();
    }

    // ---------------- predicados de itens reais do no (M1) ----------------

    public List<Question> realQuestions(Long topicId) {
        if (topicId == null) return List.of();
        return distinctReal(questionRepository.findByTopicId(topicId),
                q -> ContentReadiness.isRealNodeQuestion(q, topicId), Question::getText);
    }

    public List<Flashcard> realFlashcards(Long topicId) {
        if (topicId == null) return List.of();
        return distinctReal(flashcardRepository.findByTopicId(topicId),
                f -> ContentReadiness.isRealNodeFlashcard(f, topicId), Flashcard::getFront);
    }

    public List<Exercise> realExercises(Long topicId) {
        if (topicId == null) return List.of();
        return distinctReal(exerciseRepository.findByTopicId(topicId),
                e -> ContentReadiness.isRealNodeExercise(e, topicId), Exercise::getTitle);
    }

    private static <T> List<T> distinctReal(List<T> items,
                                            java.util.function.Predicate<T> predicate,
                                            java.util.function.Function<T, String> textExtractor) {
        if (items == null) return List.of();
        Map<String, T> distinct = new java.util.LinkedHashMap<>();
        for (T item : items) {
            if (!predicate.test(item)) continue;
            String key = ContentReadiness.normalize(textExtractor.apply(item));
            if (!key.isEmpty()) distinct.putIfAbsent(key, item);
        }
        return List.copyOf(distinct.values());
    }

    /** Ids de itens reais do no, usados nas consultas de progresso (Etapa N). */
    public List<Long> realQuestionIds(Long topicId) {
        return realQuestions(topicId).stream().map(Question::getId).filter(java.util.Objects::nonNull).toList();
    }

    public List<Long> realExerciseIds(Long topicId) {
        return realExercises(topicId).stream().map(Exercise::getId).filter(java.util.Objects::nonNull).toList();
    }

    public List<Long> realFlashcardIds(Long topicId) {
        return realFlashcards(topicId).stream().map(Flashcard::getId).filter(java.util.Objects::nonNull).toList();
    }

    // ---------------- seed idempotente do catalogo (M2) ----------------

    /** Aplica o catalogo a todos os nos TOPIC; aceita slug opcional (null = todas). */
    @Transactional
    public Map<String, Object> seedAll(String slug) {
        int nodes = 0, questions = 0, flashcards = 0, exercises = 0;
        int summariesUpdated = 0, summariesPreserved = 0, withoutPack = 0;
        List<RoadmapNode> all = nodeRepository.findAll();
        for (RoadmapNode node : all == null ? List.<RoadmapNode>of() : all) {
            if (!RoadmapService.KIND_TOPIC.equals(node.getKind())) continue;
            if (slug != null && !slug.isBlank()) {
                String nodeSlug = node.getRoadmap() == null ? null : node.getRoadmap().getSlug();
                if (nodeSlug == null || !nodeSlug.equalsIgnoreCase(slug.trim())) continue;
            }
            NodePack pack = packFor(node.getTitle());
            if (pack == null) {
                withoutPack++;
                continue;
            }
            nodes++;
            Map<String, Object> r = seedNodePack(node, pack);
            questions += ((Number) r.get("questionsCreated")).intValue();
            flashcards += ((Number) r.get("flashcardsCreated")).intValue();
            exercises += ((Number) r.get("exercisesCreated")).intValue();
            if (Boolean.TRUE.equals(r.get("summaryUpdated"))) summariesUpdated++;
            if (Boolean.TRUE.equals(r.get("summaryPreserved"))) summariesPreserved++;
        }
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("status", "ok");
        report.put("slug", slug == null || slug.isBlank() ? "all" : slug.trim().toLowerCase());
        report.put("packs", packs.size());
        report.put("nodes", nodes);
        report.put("withoutPack", withoutPack);
        report.put("questionsCreated", questions);
        report.put("flashcardsCreated", flashcards);
        report.put("exercisesCreated", exercises);
        report.put("summariesUpdated", summariesUpdated);
        report.put("summariesPreserved", summariesPreserved);
        return report;
    }

    @Transactional
    public Map<String, Object> seedAll() {
        return seedAll(null);
    }

    @Transactional
    public Map<String, Object> seedNode(RoadmapNode node) {
        if (node == null || !RoadmapService.KIND_TOPIC.equals(node.getKind())) return Map.of();
        NodePack pack = packFor(node.getTitle());
        return pack == null ? Map.of() : seedNodePack(node, pack);
    }

    private Map<String, Object> seedNodePack(RoadmapNode node, NodePack pack) {
        Topic topic = topicService.ensureTopic(node.getTitle(), node.getDescription(), null);
        boolean nodeChanged = false;
        if (node.getTopic() == null || !topic.getId().equals(safeTopicId(node.getTopic()))) {
            node.setTopic(topic);
            nodeChanged = true;
        }
        if ((node.getDocsUrl() == null || node.getDocsUrl().isBlank())
                && pack.docsUrl() != null && !pack.docsUrl().isBlank()) {
            node.setDocsUrl(pack.docsUrl());
            nodeChanged = true;
        }

        Summary summary = resolveSummary(node);
        if (summary == null) {
            summary = summaryService.create(node.getTitle(), null, topic.getId());
            nodeChanged = true;
        } else if (summary.getTopic() == null || !topic.getId().equals(safeTopicId(summary.getTopic()))) {
            summaryService.update(summary.getId(), null, null, topic.getId(), false);
        }
        if (node.getSummary() == null || !summary.getId().equals(safeSummaryId(node.getSummary()))) {
            node.setSummary(summary);
            nodeChanged = true;
        }
        if (nodeChanged) nodeRepository.save(node);

        boolean summaryUpdated = false;
        boolean summaryPreserved = false;
        String content = summary.getContent();
        boolean replaceable = ContentReadiness.isSkeletonSummary(content)
                || ContentReadiness.isCatalogSummary(content)
                || content == null || content.isBlank();
        if (replaceable) {
            String catalogContent = buildSummaryContent(pack);
            if (!catalogContent.equals(content)) {
                summaryService.update(summary.getId(), null, catalogContent, null, false);
                summaryUpdated = true;
            }
        } else if (!ContentReadiness.isRealSummaryContent(content)) {
            // Resumo humano/substancial, ainda que nao atinja o piso: preservar.
            summaryPreserved = true;
        } else {
            summaryPreserved = true;
        }
        if ((summary.getSourceUrl() == null || summary.getSourceUrl().isBlank())
                && pack.docsUrl() != null && !pack.docsUrl().isBlank()) {
            summaryService.updateSourceUrl(summary.getId(), pack.docsUrl());
        }

        Set<String> questionTexts = normalizedTexts(questionRepository.findByTopicId(topic.getId()), Question::getText);
        Set<String> cardFronts = normalizedTexts(flashcardRepository.findByTopicId(topic.getId()), Flashcard::getFront);
        Set<String> exerciseTitles = normalizedTexts(exerciseRepository.findByTopicId(topic.getId()), Exercise::getTitle);
        List<String> tagsBase = List.of(ContentReadiness.TAG_NODE_PACK);

        int questionsCreated = 0;
        for (QuestionSpec q : pack.questions()) {
            if (q.text() == null || q.options() == null || q.options().size() != 4
                    || q.correctIndex() < 0 || q.correctIndex() > 3
                    || (q.explanation() == null || q.explanation().isBlank())) continue;
            String key = ContentReadiness.normalize(q.text());
            if (key.isEmpty() || !questionTexts.add(key) || MacroSeedSignatures.matchesText(q.text())) continue;
            List<String> tags = new ArrayList<>(tagsBase);
            if (q.category() != null && !q.category().isBlank()) tags.add(q.category());
            if (q.difficulty() != null && !q.difficulty().isBlank()) tags.add(q.difficulty());
            if (writer.createQuestion(q.text(), q.options(), q.correctIndex(), q.explanation(),
                    q.category(), q.difficulty(), List.copyOf(tags), "MULTIPLE_CHOICE", null, topic.getId())) {
                questionsCreated++;
            }
        }

        int flashcardsCreated = 0;
        for (FlashcardSpec f : pack.flashcards()) {
            if (f.front() == null || f.back() == null || f.back().isBlank()) continue;
            String key = ContentReadiness.normalize(f.front());
            if (key.isEmpty() || !cardFronts.add(key) || MacroSeedSignatures.matchesText(f.front())) continue;
            List<String> tags = new ArrayList<>(tagsBase);
            if (f.category() != null && !f.category().isBlank()) tags.add(f.category());
            if (f.difficulty() != null && !f.difficulty().isBlank()) tags.add(f.difficulty());
            if (writer.createFlashcard(f.front(), f.back(), f.difficulty(), List.copyOf(tags), topic.getId())) {
                flashcardsCreated++;
            }
        }

        int exercisesCreated = 0;
        for (ExerciseSpec e : pack.exercises()) {
            if (e.title() == null || e.description() == null || e.description().isBlank()) continue;
            String key = ContentReadiness.normalize(e.title());
            if (key.isEmpty() || !exerciseTitles.add(key) || MacroSeedSignatures.matchesText(e.title())) continue;
            List<String> tags = new ArrayList<>(tagsBase);
            if (e.category() != null && !e.category().isBlank()) tags.add(e.category());
            if (e.difficulty() != null && !e.difficulty().isBlank()) tags.add(e.difficulty());
            if (writer.createExercise(e.title(), e.description(), e.starterCode(), e.solution(),
                    e.difficulty(), e.category(), List.copyOf(tags), topic.getId())) {
                exercisesCreated++;
            }
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("nodeTitle", node.getTitle());
        report.put("topicId", topic.getId());
        report.put("questionsCreated", questionsCreated);
        report.put("flashcardsCreated", flashcardsCreated);
        report.put("exercisesCreated", exercisesCreated);
        report.put("summaryUpdated", summaryUpdated);
        report.put("summaryPreserved", summaryPreserved);
        return report;
    }

    public static String buildSummaryContent(NodePack pack) {
        StringBuilder sb = new StringBuilder();
        for (String section : ContentCoverageService.CCS_SECTIONS) {
            String body = pack.sections().get(section);
            if (sb.length() > 0) sb.append("\n\n");
            sb.append("## ").append(section).append("\n\n").append(body == null ? "" : body.trim());
        }
        sb.append("\n\n").append(ContentReadiness.CATALOG_MARKER).append("\n");
        return sb.toString();
    }

    private static <T> Set<String> normalizedTexts(List<T> items, java.util.function.Function<T, String> extractor) {
        Set<String> result = new HashSet<>();
        if (items == null) return result;
        for (T item : items) {
            String value = ContentReadiness.normalize(extractor.apply(item));
            if (!value.isEmpty()) result.add(value);
        }
        return result;
    }

    private Summary resolveSummary(RoadmapNode node) {
        if (node == null) return null;
        Summary attached = null;
        try {
            attached = node.getSummary();
            if (attached != null) {
                attached.getContent();
                return attached;
            }
        } catch (Exception ignored) {
            // proxy sem sessao
        }
        Long summaryId = null;
        if (attached != null) {
            try { summaryId = attached.getId(); } catch (Exception ignored) { summaryId = null; }
        }
        Summary summary = null;
        if (summaryId != null) {
            try { summary = summaryService.findInitializedById(summaryId); } catch (Exception ignored) { summary = null; }
        }
        if (summary == null && node.getTitle() != null) {
            try { summary = summaryService.findInitializedByTitle(node.getTitle()); } catch (Exception ignored) { summary = null; }
        }
        return summary;
    }

    private static Long safeTopicId(Topic topic) {
        try { return topic.getId(); } catch (Exception e) { return null; }
    }

    private static Long safeSummaryId(Summary summary) {
        try { return summary.getId(); } catch (Exception e) { return null; }
    }
}
