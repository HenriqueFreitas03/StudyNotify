package org.example.service;

import org.example.dto.ContentCoverage;
import org.example.dto.NodeCoverage;
import org.example.dto.SummaryCompleteness;
import org.example.entity.Flashcard;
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
    private final ContentSeedWriter writer;

    @Value("${studynotify.content.min-questions:15}")
    private int minQuestions = 15;

    @Value("${studynotify.content.min-flashcards:10}")
    private int minFlashcards = 10;

    @Value("${studynotify.content.min-summaries:1}")
    private int minSummaries = 1;

    @Value("${studynotify.content.min-exercises:3}")
    private int minExercises = 3;

    @Value("${studynotify.content.node.min-questions:5}")
    private int nodeMinQuestions = 5;

    @Value("${studynotify.content.node.min-flashcards:3}")
    private int nodeMinFlashcards = 3;

    @Value("${studynotify.content.node.min-exercises:1}")
    private int nodeMinExercises = 1;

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
        this.writer = writer;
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
        long q = topicId == null ? 0 : nullSafe(questionService.findAll(topicId, null)).size();
        long f = topicId == null ? 0 : nullSafe(flashcardService.findAll(topicId)).size();
        long e = topicId == null || exerciseService == null ? 0 : nullSafe(exerciseService.findAll(topicId, null)).size();
        boolean summaryComplete = summary != null && isComplete(summary.getContent());

        List<String> missing = new ArrayList<>();
        if (summary == null) missing.add("resumo");
        else if (!summaryComplete) missing.add("resumo CCS");
        if (q < nodeMinQuestions) missing.add("questões<" + nodeMinQuestions);
        if (f < nodeMinFlashcards) missing.add("flashcards<" + nodeMinFlashcards);
        if (e < nodeMinExercises) missing.add("exercícios<" + nodeMinExercises);

        boolean complete = missing.isEmpty();
        return new NodeCoverage(node.getId(),
                node.getRoadmap() == null ? null : node.getRoadmap().getSlug(),
                node.getTitle(), topicId, topic == null ? null : topic.getName(),
                summary == null ? null : summary.getId(), summaryComplete, q, f, e, complete, missing);
    }

    /**
     * Preenche conteudo faltante de todos os nos (idempotente): garante topico e
     * resumo vinculados, resumo CCS, >=5 questoes, >=1 exercicio e >=3 flashcards.
     */
    @Transactional
    public Map<String, Object> fillNodeCoverage() {
        if (nodeRepository == null || writer == null || enrichmentService == null) {
            throw new IllegalStateException("preenchimento de conteudo indisponivel");
        }
        int nodes = 0;
        int summaries = 0;
        int questionsCreated = 0;
        int flashcardsCreated = 0;
        int exercisesCreated = 0;

        for (RoadmapNode node : nullSafe(nodeRepository.findAll())) {
            if (!RoadmapService.KIND_TOPIC.equals(node.getKind())) continue;
            nodes++;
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

            if (!isComplete(summary.getContent())) {
                summary = enrichmentService.enrichSummary(summary.getId(), false);
            }

            if (curatedContentSeedService != null) {
                try {
                    curatedContentSeedService.seedTopic(topic);
                } catch (Exception ignored) {
                    // conteudo curado e best-effort; conteudo generico garante os minimos
                }
            }

            long q = nullSafe(questionService.findAll(topic.getId(), null)).size();
            long f = nullSafe(flashcardService.findAll(topic.getId())).size();
            long e = exerciseService == null ? 0 : nullSafe(exerciseService.findAll(topic.getId(), null)).size();

            int qi = 0;
            while (q < nodeMinQuestions && qi < 50) {
                if (writer.createQuestion(questionText(topic, qi), genericOptions(topic, qi), qi % 4,
                        "Alternativa correta reforca boas praticas de " + topic.getName()
                                + ". As demais ignoram requisitos, medicao ou testes.",
                        "seed", "MEDIUM", List.of("seed", "generico"), "MULTIPLE_CHOICE", null, topic.getId())) {
                    questionsCreated++;
                    q++;
                }
                qi++;
            }

            int fi = 0;
            while (f < nodeMinFlashcards && fi < 20) {
                String[] card = genericFlashcard(topic, fi);
                if (writer.createFlashcard(card[0], card[1], "MEDIUM", List.of("seed", "generico"), topic.getId())) {
                    flashcardsCreated++;
                    f++;
                }
                fi++;
            }

            if (e < nodeMinExercises) {
                if (writer.createExercise(exerciseTitle(topic),
                        "Aplique " + topic.getName() + " em um exemplo minimo: reproduza o conceito, altere parametros e registre o aprendizado.",
                        "// TODO: implemente um exemplo de " + topic.getName(),
                        "Explique com suas palavras, implemente o exemplo minimo e descreva os trade-offs de "
                                + topic.getName() + ".",
                        "MEDIUM", "seed", List.of("seed", "generico"), topic.getId())) {
                    exercisesCreated++;
                }
            }
        }

        List<NodeCoverage> after = nodeCoverage();
        long complete = after.stream().filter(NodeCoverage::complete).count();
        Map<String, Object> result = new HashMap<>();
        result.put("status", "ok");
        result.put("nodes", nodes);
        result.put("summariesCreated", summaries);
        result.put("questionsCreated", questionsCreated);
        result.put("flashcardsCreated", flashcardsCreated);
        result.put("exercisesCreated", exercisesCreated);
        result.put("nodesComplete", complete);
        result.put("nodesTotal", after.size());
        return result;
    }

    private Summary resolveSummary(RoadmapNode node) {
        Summary summary = node.getSummary();
        if (summary == null && node.getTitle() != null) {
            summary = summaryService.findAll().stream()
                    .filter(s -> s.getTitle() != null && s.getTitle().equalsIgnoreCase(node.getTitle()))
                    .findFirst().orElse(null);
        }
        return summary;
    }

    private Topic resolveTopic(RoadmapNode node, Summary summary) {
        if (node.getTopic() != null) return node.getTopic();
        if (summary != null && summary.getTopic() != null) return summary.getTopic();
        String title = summary == null ? node.getTitle() : summary.getTitle();
        if (title == null || title.isBlank()) return null;
        return nullSafe(topicService.findAll()).stream()
                .filter(t -> t.getName() != null && t.getName().equalsIgnoreCase(title))
                .findFirst().orElse(null);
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
        return switch (index % 3) {
            case 0 -> new String[]{"O que e " + name + "?",
                    topic.getDescription() == null || topic.getDescription().isBlank()
                            ? name + " e um conceito da trilha de estudos; explique a definicao e sua importancia."
                            : topic.getDescription()};
            case 1 -> new String[]{"Boas praticas em " + name,
                    "Comece simples, defina requisitos, meca antes de otimizar, teste cenarios de falha e documente decisoes."};
            default -> new String[]{"Como revisar " + name + "?",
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
