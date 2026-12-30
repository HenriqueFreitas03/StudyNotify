package org.example.service;

import org.example.dto.ContentCoverage;
import org.example.dto.NodeCoverage;
import org.example.dto.SummaryCompleteness;
import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.example.repository.RoadmapNodeRepository;
import org.springframework.beans.factory.annotation.Autowired;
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
    private final RoadmapNodeRepository nodeRepository;
    private final ContentEnrichmentService enrichmentService;
    private final CuratedContentSeedService curatedContentSeedService;
    /** Seed do catalogo versionado de nos (M2); ausente em testes unitarios com mocks. */
    private NodeContentCatalogService catalogService;

    @Autowired(required = false)
    public void setCatalogService(NodeContentCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @Value("${studynotify.content.min-questions:15}")
    private int minQuestions = 15;

    @Value("${studynotify.content.min-flashcards:10}")
    private int minFlashcards = 10;

    @Value("${studynotify.content.min-summaries:1}")
    private int minSummaries = 1;

    @Value("${studynotify.content.min-exercises:3}")
    private int minExercises = 3;

    @Value("${studynotify.content.node.min-questions:8}")
    private int nodeMinQuestions = 8;

    @Value("${studynotify.content.node.min-flashcards:5}")
    private int nodeMinFlashcards = 5;

    @Value("${studynotify.content.node.min-exercises:2}")
    private int nodeMinExercises = 2;

    public static final List<String> CCS_SECTIONS = List.of(
            "Visao geral", "Conceitos-chave", "Funcionamento interno", "Exemplo pratico",
            "Boas praticas", "Erros comuns", "Pontos-chave de revisao", "Referencias");

    public ContentCoverageService(TopicService topicService,
                                 QuestionService questionService,
                                 FlashcardService flashcardService,
                                 SummaryService summaryService) {
        this(topicService, questionService, flashcardService, summaryService, null, null, null, null, null);
    }

    public ContentCoverageService(TopicService topicService,
                                 QuestionService questionService,
                                 FlashcardService flashcardService,
                                 SummaryService summaryService,
                                 ExerciseService exerciseService) {
        this(topicService, questionService, flashcardService, summaryService, exerciseService,
                null, null, null, null);
    }

    @Autowired
    public ContentCoverageService(TopicService topicService,
                                 QuestionService questionService,
                                 FlashcardService flashcardService,
                                 SummaryService summaryService,
                                 ExerciseService exerciseService,
                                 RoadmapNodeRepository nodeRepository,
                                 ContentEnrichmentService enrichmentService,
                                 CuratedContentSeedService curatedContentSeedService,
                                 ContentSeedWriter writer) {
        this.topicService = topicService;
        this.questionService = questionService;
        this.flashcardService = flashcardService;
        this.summaryService = summaryService;
        this.exerciseService = exerciseService;
        this.nodeRepository = nodeRepository;
        this.enrichmentService = enrichmentService;
        this.curatedContentSeedService = curatedContentSeedService;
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

    // ---------------- cobertura por no do roadmap (J5) ----------------

    @Transactional(readOnly = true)
    public List<NodeCoverage> nodeCoverage() {
        List<RoadmapNode> nodes = nodeRepository == null ? List.of() : nullSafe(nodeRepository.findAll());
        List<NodeCoverage> result = new ArrayList<>();
        for (RoadmapNode node : nodes) {
            if (!RoadmapService.KIND_TOPIC.equals(node.getKind())) continue;
            result.add(coverageOf(node));
        }
        result.sort(Comparator
                .comparing(NodeCoverage::complete)
                .thenComparing(NodeCoverage::roadmapSlug, Comparator.nullsLast(String::compareTo))
                .thenComparing(NodeCoverage::nodeTitle, Comparator.nullsLast(String::compareTo)));
        return result;
    }

    public NodeCoverage coverageOf(RoadmapNode node) {
        Summary summary = resolveSummary(node);
        Topic topic = resolveTopic(node, summary);
        Long topicId = topic == null ? null : topic.getId();
        List<Question> questions = topicId == null ? List.of() : nullSafe(questionService.findAll(topicId, null));
        List<Flashcard> flashcards = topicId == null ? List.of() : nullSafe(flashcardService.findAll(topicId));
        List<org.example.entity.Exercise> exercises = topicId == null || exerciseService == null
                ? List.of() : nullSafe(exerciseService.findAll(topicId, null));
        long q = questions.size();
        long f = flashcards.size();
        long e = exercises.size();
        // Etapa M1: contagem de prontidao exclui assinaturas macro, genericos e duplicatas normalizadas.
        long realQ = distinctRealCount(questions, x -> ContentReadiness.isRealNodeQuestion(x, topicId), Question::getText);
        long realF = distinctRealCount(flashcards, x -> ContentReadiness.isRealNodeFlashcard(x, topicId), org.example.entity.Flashcard::getFront);
        long realE = distinctRealCount(exercises, x -> ContentReadiness.isRealNodeExercise(x, topicId), org.example.entity.Exercise::getTitle);
        boolean summaryReal = ContentReadiness.isRealSummary(summary);
        String docsUrl = node.getDocsUrl();
        boolean hasDocsUrl = docsUrl != null && !docsUrl.isBlank();

        List<String> missing = ContentReadiness.missing(summaryReal, realQ, realF, realE, hasDocsUrl,
                nodeMinQuestions, nodeMinFlashcards, nodeMinExercises);
        String contentStatus = ContentReadiness.status(summaryReal, realQ, realF, realE, hasDocsUrl, missing);
        boolean complete = ContentReadiness.STATUS_READY.equals(contentStatus);
        return new NodeCoverage(node.getId(),
                node.getRoadmap() == null ? null : node.getRoadmap().getSlug(),
                node.getTitle(), topicId, topic == null ? null : topic.getName(),
                summary == null ? null : summary.getId(), summaryReal, q, f, e,
                docsUrl, hasDocsUrl, complete, missing, contentStatus, realQ, realF, realE);
    }

    @Transactional(readOnly = true)
    public List<NodeCoverage> nodeCoverageByRoadmap(String slug) {
        if (slug == null || slug.isBlank()) return nodeCoverage();
        String normalized = slug.trim().toLowerCase(Locale.ROOT);
        return nodeCoverage().stream()
                .filter(c -> c.roadmapSlug() != null && c.roadmapSlug().equalsIgnoreCase(normalized))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> nodeCoverageReport() {
        List<NodeCoverage> all = nodeCoverage();
        Map<String, List<NodeCoverage>> byRoadmap = new HashMap<>();
        for (NodeCoverage c : all) {
            String key = c.roadmapSlug() == null ? "(sem-roadmap)" : c.roadmapSlug();
            byRoadmap.computeIfAbsent(key, k -> new ArrayList<>()).add(c);
        }
        List<Map<String, Object>> report = new ArrayList<>();
        for (Map.Entry<String, List<NodeCoverage>> entry : byRoadmap.entrySet()) {
            List<NodeCoverage> items = entry.getValue();
            long complete = items.stream().filter(NodeCoverage::isReady).count();
            long generic = items.stream().filter(c -> ContentReadiness.STATUS_GENERIC.equals(c.contentStatus())).count();
            long empty = items.stream().filter(c -> ContentReadiness.STATUS_EMPTY.equals(c.contentStatus())).count();
            long missingSummary = items.stream().filter(c -> c.summaryId() == null).count();
            long missingCcs = items.stream().filter(c -> !c.summaryComplete()).count();
            long missingQuestions = items.stream().filter(c -> c.realQuestions() < nodeMinQuestions).count();
            long missingFlashcards = items.stream().filter(c -> c.realFlashcards() < nodeMinFlashcards).count();
            long missingExercises = items.stream().filter(c -> c.realExercises() < nodeMinExercises).count();
            long missingDocs = items.stream().filter(c -> !c.hasDocsUrl()).count();
            Map<String, Object> row = new HashMap<>();
            row.put("roadmapSlug", entry.getKey());
            row.put("nodesTotal", items.size());
            row.put("nodesComplete", complete);
            row.put("nodesIncomplete", items.size() - complete);
            row.put("nodesGeneric", generic);
            row.put("nodesEmpty", empty);
            row.put("percentComplete", items.isEmpty() ? 0.0 : Math.round(complete * 10000.0 / items.size()) / 100.0);
            row.put("missingSummary", missingSummary);
            row.put("missingCcs", missingCcs);
            row.put("missingQuestions", missingQuestions);
            row.put("missingFlashcards", missingFlashcards);
            row.put("missingExercises", missingExercises);
            row.put("missingDocsUrl", missingDocs);
            row.put("minQuestions", nodeMinQuestions);
            row.put("minFlashcards", nodeMinFlashcards);
            row.put("minExercises", nodeMinExercises);
            report.add(row);
        }
        report.sort(Comparator.comparing(r -> String.valueOf(r.get("roadmapSlug"))));
        return report;
    }
    /**
     * Preenche apenas conteudo curado dos nos (idempotente, Etapa L1): garante topico
     * e resumo vinculados, enriquece resumos com catalogo curado e semeia questoes,
     * flashcards e exercicios curados. Nao gera mais placeholders genericos: nos sem
     * curadoria permanecem marcados como "em preparacao". Dados existentes nao sao
     * apagados, apenas excluidos da prontidao real.
     */
    @Transactional
    public Map<String, Object> fillNodeCoverage() {
        return fillNodeCoverage(null);
    }

    /** slug nulo/vazio = todas as trilhas (default adotado na Etapa K2). */
    @Transactional
    public Map<String, Object> fillNodeCoverage(String slug) {
        if (nodeRepository == null || enrichmentService == null) {
            throw new IllegalStateException("preenchimento de conteudo indisponivel");
        }
        String normalizedSlug = (slug == null || slug.isBlank()) ? null : slug.trim().toLowerCase(Locale.ROOT);
        int nodes = 0;
        int summaries = 0;
        int questionsCreated = 0;
        int flashcardsCreated = 0;
        int exercisesCreated = 0;

        for (RoadmapNode node : nullSafe(nodeRepository.findAll())) {
            if (!RoadmapService.KIND_TOPIC.equals(node.getKind())) continue;
            if (normalizedSlug != null) {
                String nodeSlug = node.getRoadmap() == null ? null : node.getRoadmap().getSlug();
                if (nodeSlug == null || !nodeSlug.equalsIgnoreCase(normalizedSlug)) continue;
            }
            nodes++;
            if (catalogService != null && catalogService.packFor(node.getTitle()) != null) {
                Map<String, Object> r = catalogService.seedNode(node);
                questionsCreated += ((Number) r.get("questionsCreated")).intValue();
                flashcardsCreated += ((Number) r.get("flashcardsCreated")).intValue();
                exercisesCreated += ((Number) r.get("exercisesCreated")).intValue();
                continue;
            }
            Summary summary = resolveSummary(node);
            Topic topic = resolveTopic(node, summary);

            if (topic == null) {
                topic = topicService.ensureTopic(node.getTitle(), node.getDescription(), null);
                node.setTopic(topic);
                nodeRepository.save(node);
            } else if (node.getTopic() == null) {
                node.setTopic(topic);
                nodeRepository.save(node);
            }

            if (summary == null) {
                summary = summaryService.create(node.getTitle(), null, topic.getId());
                node.setSummary(summary);
                nodeRepository.save(node);
                summaries++;
            } else if (summary.getTopic() == null) {
                summary = summaryService.update(summary.getId(), null, null, topic.getId(), false);
            }

            boolean curated = topic != null && MacroTopics.isMacroName(topic.getName());
            if (curated && !ContentReadiness.isRealSummary(summary)) {
                Summary enriched = enrichmentService.enrichSummary(summary.getId(), false);
                if (enriched != null) summary = enriched;
            }

            String sourceUrl = summary == null ? null : summary.getSourceUrl();
            if ((node.getDocsUrl() == null || node.getDocsUrl().isBlank())
                    && sourceUrl != null && !sourceUrl.isBlank()) {
                node.setDocsUrl(sourceUrl.trim());
                nodeRepository.save(node);
            }

            if (curated && curatedContentSeedService != null) {
                try {
                    curatedContentSeedService.seedTopic(topic);
                } catch (Exception ignored) {
                    // curadoria e best-effort; lacunas ficam visiveis no relatorio
                }
            }
        }

        List<NodeCoverage> after = nodeCoverageByRoadmap(normalizedSlug);
        long complete = after.stream().filter(NodeCoverage::isReady).count();
        long generic = after.stream().filter(c -> ContentReadiness.STATUS_GENERIC.equals(c.contentStatus())).count();
        long empty = after.stream().filter(c -> ContentReadiness.STATUS_EMPTY.equals(c.contentStatus())).count();
        Map<String, Object> result = new HashMap<>();
        result.put("status", "ok");
        result.put("slug", normalizedSlug == null ? "all" : normalizedSlug);
        result.put("nodes", nodes);
        result.put("summariesCreated", summaries);
        result.put("questionsCreated", questionsCreated);
        result.put("flashcardsCreated", flashcardsCreated);
        result.put("exercisesCreated", exercisesCreated);
        result.put("nodesComplete", complete);
        result.put("nodesGeneric", generic);
        result.put("nodesEmpty", empty);
        result.put("nodesTotal", after.size());
        return result;
    }

    private static <T> long distinctRealCount(List<T> items,
                                              java.util.function.Predicate<T> predicate,
                                              java.util.function.Function<T, String> textExtractor) {
        Map<String, T> distinct = new java.util.LinkedHashMap<>();
        for (T item : nullSafe(items)) {
            if (!predicate.test(item)) continue;
            String key = ContentReadiness.normalize(textExtractor.apply(item));
            if (!key.isEmpty()) distinct.putIfAbsent(key, item);
        }
        return distinct.size();
    }

    private Summary resolveSummary(RoadmapNode node) {
        if (node == null) return null;
        Summary attached = null;
        try {
            attached = node.getSummary();
            if (attached != null) {
                // so reaproveita se ja estiver inicializado; proxy sem sessao cai aqui
                attached.getContent();
                return attached;
            }
        } catch (Exception ignored) {
            // proxy LazyInitializationException: recarrega em transacao propria
        }
        Long summaryId = null;
        if (attached != null) {
            try { summaryId = attached.getId(); } catch (Exception ignored) { summaryId = null; }
        }
        Summary summary = null;
        if (summaryId != null) {
            try {
                summary = summaryService.findInitializedById(summaryId);
            } catch (Exception ignored) {
                summary = null;
            }
        }
        if (summary == null && node.getTitle() != null) {
            try {
                summary = summaryService.findInitializedByTitle(node.getTitle());
            } catch (Exception ignored) {
                summary = null;
            }
        }
        return summary;
    }

    private Topic resolveTopic(RoadmapNode node, Summary summary) {
        try {
            if (node.getTopic() != null) return node.getTopic();
        } catch (Exception ignored) {
            // lazy proxy quebrado / sessao ausente
        }
        try {
            if (summary != null && summary.getTopic() != null) return summary.getTopic();
        } catch (Exception ignored) {
            // lazy proxy quebrado / sessao ausente
        }
        String title = null;
        try {
            title = summary == null ? node.getTitle() : summary.getTitle();
        } catch (Exception ignored) {
            try { title = node.getTitle(); } catch (Exception ignored2) { title = null; }
        }
        if (title == null || title.isBlank()) return null;
        try {
            final String resolvedTitle = title;
            return nullSafe(topicService.findAll()).stream()
                    .filter(t -> t.getName() != null && t.getName().equalsIgnoreCase(resolvedTitle))
                    .findFirst().orElse(null);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String questionText(Topic topic, int index) {
        String base = "Sobre " + topic.getName() + ": qual alternativa descreve uma pratica correta?";
        return index == 0 ? base : base + " (variacao " + (index + 1) + ")";
    }

    private List<String> genericOptions(Topic topic, int index) {
        String correct = "Aplicar " + topic.getName() + " com requisitos claros, medicao e testes.";
        List<String> options = new ArrayList<>();
        options.add("Ignorar requisitos e copiar solucoes prontas.");
        options.add(correct);
        options.add("Otimizar antes de medir resultados.");
        options.add("Dispensar testes e observabilidade.");
        // rotaciona a correta para a posicao index % 4
        int target = index % 4;
        List<String> rotated = new ArrayList<>(List.of("", "", "", ""));
        int cursor = 0;
        for (int i = 0; i < 4; i++) {
            if (i == target) rotated.set(i, correct);
            else {
                while (options.get(cursor).equals(correct)) cursor++;
                rotated.set(i, options.get(cursor++));
            }
        }
        return rotated;
    }

    private static String[] genericFlashcard(Topic topic, int index) {
        String name = topic.getName();
        // front tem constraint unica por topico: repete o padrao apenas com variacao explicita.
        String suffix = index < 3 ? "" : " (variacao " + (index / 3 + 1) + ")";
        return switch (index % 3) {
            case 0 -> new String[]{"O que e " + name + "?" + suffix,
                    topic.getDescription() == null || topic.getDescription().isBlank()
                            ? name + " e um conceito da trilha de estudos; explique a definicao e sua importancia."
                            : topic.getDescription()};
            case 1 -> new String[]{"Boas praticas em " + name + suffix,
                    "Comece simples, defina requisitos, meca antes de otimizar, teste cenarios de falha e documente decisoes."};
            default -> new String[]{"Como revisar " + name + "?" + suffix,
                    "Explique com suas palavras, implemente um exemplo minimo e liste os principais trade-offs."};
        };
    }

    private static String exerciseTitle(Topic topic) {
        return topic.getName() + ": exercicio pratico";
    }

    // ---------------- completude de resumos (CCS) ----------------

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
