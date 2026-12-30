package org.example.service;

import org.example.dto.ContentCoverage;
import org.example.dto.NodeCoverage;
import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.Roadmap;
import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContentCoverageServiceTest {

    @Mock
    private TopicService topicService;
    @Mock
    private QuestionService questionService;
    @Mock
    private FlashcardService flashcardService;
    @Mock
    private SummaryService summaryService;
    @Mock
    private ExerciseService exerciseService;
    @Mock
    private org.example.repository.RoadmapNodeRepository nodeRepository;
    @Mock
    private ContentEnrichmentService enrichmentService;
    @Mock
    private CuratedContentSeedService curatedContentSeedService;
    @Mock
    private ContentSeedWriter writer;

    private ContentCoverageService service;
    private ContentCoverageService nodeService;

    @BeforeEach
    void setUp() {
        service = new ContentCoverageService(topicService, questionService, flashcardService,
                summaryService, exerciseService);
        ReflectionTestUtils.setField(service, "minQuestions", 15);
        ReflectionTestUtils.setField(service, "minFlashcards", 10);
        ReflectionTestUtils.setField(service, "minSummaries", 1);
        ReflectionTestUtils.setField(service, "minExercises", 3);

        nodeService = new ContentCoverageService(topicService, questionService, flashcardService,
                summaryService, exerciseService, nodeRepository, enrichmentService,
                curatedContentSeedService, writer);
        ReflectionTestUtils.setField(nodeService, "nodeMinQuestions", 5);
        ReflectionTestUtils.setField(nodeService, "nodeMinFlashcards", 3);
        ReflectionTestUtils.setField(nodeService, "nodeMinExercises", 1);
    }

    private void setupCounts(int exercises) {
        Topic topic = new Topic();
        topic.setId(1L);
        topic.setName("Java");
        when(topicService.findAll()).thenReturn(List.of(topic));
        when(questionService.findAll(1L, null)).thenReturn(Collections.nCopies(15, new Question()));
        when(summaryService.findAll(1L)).thenReturn(Collections.nCopies(1, new Summary()));
        when(exerciseService.findAll(1L, null)).thenReturn(Collections.nCopies(exercises, new org.example.entity.Exercise()));
        List<Flashcard> cards = new java.util.ArrayList<>();
        for (int i = 0; i < 10; i++) {
            Flashcard card = new Flashcard();
            card.setTopic(topic);
            cards.add(card);
        }
        when(flashcardService.findAll()).thenReturn(cards);
    }

    @Test
    void coverage_reportsExerciseGap() {
        setupCounts(2);
        ContentCoverage coverage = service.coverage().get(0);
        assertTrue(coverage.gap());
        assertTrue(coverage.gapReasons().contains("exercícios<3"));
        assertFalse(service.topGaps(1).isEmpty());
    }

    @Test
    void coverage_withoutGaps_whenThresholdMet() {
        setupCounts(3);
        ContentCoverage coverage = service.coverage().get(0);
        assertFalse(coverage.gap());
        assertEquals(3, coverage.exercises());
    }

    @Test
    void missingSectionHeaders_ignoresInlineMentionsAndAccents() {
        String content = "Visao geral e boas praticas aparecem no texto, mas sem cabecalhos.\n"
                + "## Visão geral\n\nconteudo\n";
        List<String> missing = ContentCoverageService.missingSectionHeaders(content);
        assertFalse(missing.contains("Visao geral"));
        assertTrue(missing.contains("Conceitos-chave"));
        assertTrue(missing.contains("Referencias"));
    }

    @Test
    void missingSectionHeaders_matchesSuffixButNotArbitraryPrefix() {
        String content = "## Visao geralX\n\n## Erros comuns / trade-offs\n\n";
        List<String> missing = ContentCoverageService.missingSectionHeaders(content);
        assertTrue(missing.contains("Visao geral"), "Visao geralX nao deve contar como Visao geral");
        assertFalse(missing.contains("Erros comuns"), "sufixo com separador deve contar");
    }

    @Test
    void isComplete_requiresAllEightCcsHeaders() {
        String sevenHeaders = "## Visao geral\n\n## Conceitos-chave\n\n## Funcionamento interno\n\n"
                + "## Exemplo pratico\n\n## Boas praticas\n\n## Erros comuns\n\n## Referencias\n";
        assertFalse(ContentCoverageService.isComplete(sevenHeaders));
        assertFalse(ContentCoverageService.isComplete("## Alpha\n\n## Beta\n\n## Gamma\n\n## Delta\n\n"
                + "## Epsilon\n\n## Zeta\n\n## Eta\n\n## Theta\n"));

        String eightHeaders = sevenHeaders + "\n## Pontos-chave de revisao\n";
        assertTrue(ContentCoverageService.isComplete(eightHeaders));
    }

    /** Resumo CCS com 8 secoes e corpo substancial acima do piso do gate (Etapa M1). */
    private String ccsContent() {
        String filler = " Este ponto e detalhado com criterios verificaveis, contrapartidas de "
                + "implementacao, exemplo observavel e consequencia pratica quando ignorado em projetos reais.";
        StringBuilder sb = new StringBuilder();
        String[] bodies = {
                "Visao geral do no com contexto, motivacao, fronteira de aplicacao e o problema concreto que resolve"
                        + filler + filler,
                "- Conceito A: definicao operacional, invariantes e unidade de medida." + filler + filler
                        + "\n- Conceito B: relacao com o conceito A, limites e excecoes conhecidas." + filler,
                "Fluxo interno passo a passo: entrada, validacao, transformacao, persistencia e saida."
                        + filler + filler + " Cada etapa pode falhar de modo independente e exige tratamento explicito.",
                "```java\nint exemplo = calcular(parametroValidado);\n```\n\n"
                        + "O exemplo acima isola a regra essencial do no e permite reproduzir o comportamento"
                        + filler + filler,
                "Validar entradas, medir antes de otimizar, escrever testes de falha, documentar decisoes"
                        + filler + filler + " e revisar hipoteses com dados reais de execucao.",
                "Confundir responsabilidades, ignorar casos de borda, acoplar regra a infraestrutura"
                        + filler + filler + " e omitir observabilidade nos caminhos criticos.",
                "- Explicar o mecanismo com proprias palavras." + filler + filler
                        + "\n- Implementar um exemplo minimo e testar uma falha injetada." + filler,
                "Documentacao oficial, guia de referencia da tecnologia, notas de versao e exemplos"
                        + filler + filler + " mantidos pelo projeto upstream."
        };
        String[] headers = ContentCoverageService.CCS_SECTIONS.toArray(new String[0]);
        for (int i = 0; i < headers.length; i++) {
            if (sb.length() > 0) sb.append("\n\n");
            sb.append("## ").append(headers[i]).append("\n\n").append(bodies[i]);
        }
        sb.append("\n\n<!-- node-pack:v1 -->\n");
        return sb.toString();
    }

    private List<Question> realQuestions(Topic topic, int count) {
        List<Question> qs = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Question q = new Question();
            q.setText("Questao especifica " + i + " sobre " + topic.getName() + " do no?");
            q.setTopic(topic);
            qs.add(q);
        }
        return qs;
    }

    private List<Flashcard> realFlashcards(Topic topic, int count) {
        List<Flashcard> fs = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Flashcard f = new Flashcard();
            f.setFront("Frente especifica " + i + " de " + topic.getName() + "?");
            f.setBack("Resposta detalhada " + i + " do no.");
            f.setTopic(topic);
            fs.add(f);
        }
        return fs;
    }

    private List<org.example.entity.Exercise> realExercises(Topic topic, int count) {
        List<org.example.entity.Exercise> es = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            org.example.entity.Exercise e = new org.example.entity.Exercise();
            e.setTitle("Exercicio especifico " + i + " de " + topic.getName());
            e.setTopic(topic);
            es.add(e);
        }
        return es;
    }

    private RoadmapNode nodeWith(Topic topic, Summary summary) {
        Roadmap roadmap = new Roadmap();
        roadmap.setId(1L);
        roadmap.setSlug("backend");
        RoadmapNode node = new RoadmapNode();
        node.setId(11L);
        node.setRoadmap(roadmap);
        node.setTitle("HTTP");
        node.setKind(RoadmapService.KIND_TOPIC);
        node.setTopic(topic);
        node.setSummary(summary);
        node.setDocsUrl("https://docs.example.com");
        return node;
    }

    @Test
    void nodeCoverage_completeWhenAllMinimumsMet() {
        Topic topic = new Topic();
        topic.setId(1L);
        topic.setName("HTTP");
        Summary summary = new Summary();
        summary.setId(2L);
        summary.setTitle("HTTP");
        summary.setContent(ccsContent());
        summary.setTopic(topic);

        when(questionService.findAll(1L, null)).thenReturn(realQuestions(topic, 5));
        when(flashcardService.findAll(1L)).thenReturn(realFlashcards(topic, 3));
        when(exerciseService.findAll(1L, null)).thenReturn(realExercises(topic, 1));

        NodeCoverage coverage = nodeService.coverageOf(nodeWith(topic, summary));
        assertTrue(coverage.complete());
        assertTrue(coverage.missing().isEmpty());
    }

    @Test
    void nodeCoverage_reportsMissingContent() {
        Topic topic = new Topic();
        topic.setId(1L);
        topic.setName("HTTP");
        Summary summary = new Summary();
        summary.setId(2L);
        summary.setTitle("HTTP");
        summary.setContent("texto curto");

        when(questionService.findAll(1L, null)).thenReturn(realQuestions(topic, 2));
        when(flashcardService.findAll(1L)).thenReturn(Collections.emptyList());
        when(exerciseService.findAll(1L, null)).thenReturn(Collections.emptyList());

        NodeCoverage coverage = nodeService.coverageOf(nodeWith(topic, summary));
        assertFalse(coverage.complete());
        assertTrue(coverage.missing().contains("resumo CCS real"));
        assertTrue(coverage.missing().contains("questoes reais<5"));
        assertTrue(coverage.missing().contains("flashcards reais<3"));
        assertTrue(coverage.missing().contains("exercicios reais<1"));
    }

    @Test
    void nodeCoverage_flagsMissingDocsUrl() {
        Topic topic = new Topic();
        topic.setId(1L);
        topic.setName("HTTP");
        Summary summary = new Summary();
        summary.setId(2L);
        summary.setTitle("HTTP");
        summary.setContent(ccsContent());
        summary.setTopic(topic);

        when(questionService.findAll(1L, null)).thenReturn(realQuestions(topic, 5));
        when(flashcardService.findAll(1L)).thenReturn(realFlashcards(topic, 3));
        when(exerciseService.findAll(1L, null)).thenReturn(realExercises(topic, 1));

        RoadmapNode node = nodeWith(topic, summary);
        node.setDocsUrl(null);
        NodeCoverage coverage = nodeService.coverageOf(node);
        assertFalse(coverage.complete());
        assertFalse(coverage.hasDocsUrl());
        assertTrue(coverage.missing().contains("docsUrl"));
    }

    @Test
    void nodeCoverage_genericItemsAreNotCountedAsReady() {
        Topic topic = new Topic();
        topic.setId(1L);
        topic.setName("HTTP");
        Summary summary = new Summary();
        summary.setId(2L);
        summary.setTitle("HTTP");
        summary.setTopic(topic);
        String genericBody = "## Visao geral\n\nVisao geral do tema HTTP: conceitos fundamentais, motivacao e onde aplicar no dia a dia.\n\n"
                + "## Conceitos-chave\n\nPrincipais conceitos, definicoes e terminologia essencial de HTTP.\n\n"
                + "## Funcionamento interno\n\nComo HTTP funciona internamente: fluxos, estruturas e mecanismos relevantes.\n\n"
                + "## Exemplo pratico\n\nExemplo pratico minimo de HTTP (codigo, SQL ou configuracao) para consolidar o aprendizado.\n\n"
                + "## Boas praticas\n\nBoas praticas recomendadas ao trabalhar com HTTP em projetos reais.\n\n"
                + "## Erros comuns\n\nErros comuns e trade-offs ao usar HTTP; como evita-los.\n\n"
                + "## Pontos-chave de revisao\n\nChecklist de revisao para HTTP: o que voce deve saber de cor.\n\n"
                + "## Referencias\n\nReferencias oficiais e materiais de aprofundamento sobre HTTP.\n";
        summary.setContent(genericBody);
        List<Question> genericQs = realQuestions(topic, 5);
        genericQs.forEach(q -> q.setTags(List.of("seed", "generico", "node-pack")));
        List<Flashcard> genericFs = realFlashcards(topic, 3);
        genericFs.forEach(f -> f.setTags(List.of("seed", "generico", "node-pack")));
        List<org.example.entity.Exercise> genericEs = realExercises(topic, 1);
        genericEs.forEach(e -> e.setTags(List.of("seed", "generico", "node-pack")));

        when(questionService.findAll(1L, null)).thenReturn(genericQs);
        when(flashcardService.findAll(1L)).thenReturn(genericFs);
        when(exerciseService.findAll(1L, null)).thenReturn(genericEs);

        NodeCoverage coverage = nodeService.coverageOf(nodeWith(topic, summary));
        assertFalse(coverage.complete());
        assertFalse(coverage.summaryComplete());
        assertEquals(ContentReadiness.STATUS_EMPTY, coverage.contentStatus());
        assertEquals(0, coverage.realQuestions());
        assertEquals(0, coverage.realFlashcards());
        assertEquals(0, coverage.realExercises());
        assertFalse(coverage.missing().isEmpty());
    }

    @Test
    void nodeCoverage_rejectsMacroSignaturesAndSkeletonAndDuplicates() {
        Topic topic = new Topic();
        topic.setId(1L);
        topic.setName("HTTP");
        Summary summary = new Summary();
        summary.setId(2L);
        summary.setTitle("HTTP");
        summary.setContent("## Visao geral\n\n- O que e e por que importa.\n\n"
                + "## Conceitos-chave\n\n- Termos e mecanismos principais.\n\n"
                + "## Funcionamento interno\n\nAprofunde lendo a documentacao oficial e experimentando um exemplo pequeno.\n\n"
                + "## Exemplo pratico\n\nReproduza o conceito em um projeto pequeno.\n\n"
                + "## Boas praticas\n\nComece simples e evolua.\n\n"
                + "## Erros comuns\n\nIgnorar requisitos e copiar solucoes.\n\n"
                + "## Pontos-chave de revisao\n\n- Consigo explicar o conceito com minhas palavras.\n\n"
                + "## Referencias\n\nDocumentacao oficial nao informada.\n");
        summary.setTopic(topic);
        Question macroQuestion = new Question();
        macroQuestion.setText("O que faz um servidor DNS?");
        macroQuestion.setTopic(topic);
        macroQuestion.setTags(List.of("curado", "seed", "Fundamentos de computação, redes e internet"));
        Question duplicate = realQuestions(topic, 1).get(0);

        when(questionService.findAll(1L, null)).thenReturn(List.of(macroQuestion, duplicate, duplicate));
        when(flashcardService.findAll(1L)).thenReturn(List.of());
        when(exerciseService.findAll(1L, null)).thenReturn(List.of());

        NodeCoverage coverage = nodeService.coverageOf(nodeWith(topic, summary));
        assertFalse(coverage.complete());
        assertFalse(coverage.summaryComplete());
        // Apenas o item especifico nao-macro/unico e contado (duplicata colapsada, assinatura macro rejeitada).
        assertEquals(1, coverage.realQuestions());
        assertEquals(ContentReadiness.STATUS_GENERIC, coverage.contentStatus());
    }

    @Test
    void isRealSummaryContent_rejectsGenericAndEmptyBodies() {
        String blankSection = ccsContent()
                .replaceAll("(?s)(## Visao geral\\n\\n).*?(\\n\\n## Conceitos-chave)", "$1$2");
        assertFalse(ContentReadiness.isRealSummaryContent(blankSection));
        assertFalse(ContentReadiness.isRealSummaryContent("## Visao geral\n\nVisao geral do tema X: conceitos fundamentais, motivacao e onde aplicar no dia a dia."));
        assertTrue(ContentReadiness.isRealSummaryContent(ccsContent()));
    }

    private RoadmapNode nodeWithSlug(Topic topic, Summary summary, long id, String slug) {
        RoadmapNode node = nodeWith(topic, summary);
        node.setId(id);
        node.getRoadmap().setSlug(slug);
        return node;
    }

    private void mockCompleteCounts(long topicId) {
        Topic topic = new Topic();
        topic.setId(topicId);
        topic.setName("HTTP");
        when(questionService.findAll(topicId, null)).thenReturn(realQuestions(topic, 5));
        when(flashcardService.findAll(topicId)).thenReturn(realFlashcards(topic, 3));
        when(exerciseService.findAll(topicId, null)).thenReturn(realExercises(topic, 1));
    }

    @Test
    void nodeCoverageByRoadmap_filtersBySlugIgnoringCase() {
        Topic topic = new Topic();
        topic.setId(1L);
        topic.setName("HTTP");
        Summary summary = new Summary();
        summary.setId(2L);
        summary.setTitle("HTTP");
        summary.setContent(ccsContent());
        summary.setTopic(topic);
        mockCompleteCounts(1L);

        RoadmapNode backend = nodeWithSlug(topic, summary, 11L, "backend");
        RoadmapNode frontend = nodeWithSlug(topic, summary, 12L, "frontend");
        when(nodeRepository.findAll()).thenReturn(List.of(backend, frontend));

        assertEquals(1, nodeService.nodeCoverageByRoadmap("frontend").size());
        assertEquals("frontend", nodeService.nodeCoverageByRoadmap("frontend").get(0).roadmapSlug());
        assertEquals(1, nodeService.nodeCoverageByRoadmap("BACKEND").size());
        assertEquals(2, nodeService.nodeCoverageByRoadmap(null).size());
        assertTrue(nodeService.nodeCoverageByRoadmap("inexistente").isEmpty());
    }

    @Test
    void nodeCoverageReport_groupsByRoadmapWithMissingCounts() {
        Topic topic = new Topic();
        topic.setId(1L);
        topic.setName("HTTP");
        Summary summary = new Summary();
        summary.setId(2L);
        summary.setTitle("HTTP");
        summary.setContent(ccsContent());
        summary.setTopic(topic);
        mockCompleteCounts(1L);

        RoadmapNode backend = nodeWithSlug(topic, summary, 11L, "backend");
        RoadmapNode frontend = nodeWithSlug(topic, summary, 12L, "frontend");
        frontend.setDocsUrl(null);
        when(nodeRepository.findAll()).thenReturn(List.of(backend, frontend));

        List<java.util.Map<String, Object>> report = nodeService.nodeCoverageReport();
        assertEquals(2, report.size());

        java.util.Map<String, Object> backendRow = report.stream()
                .filter(r -> "backend".equals(r.get("roadmapSlug"))).findFirst().orElseThrow();
        assertEquals(1, backendRow.get("nodesTotal"));
        assertEquals(1L, backendRow.get("nodesComplete"));
        assertEquals(0L, backendRow.get("missingDocsUrl"));

        java.util.Map<String, Object> frontendRow = report.stream()
                .filter(r -> "frontend".equals(r.get("roadmapSlug"))).findFirst().orElseThrow();
        assertEquals(1, frontendRow.get("nodesTotal"));
        assertEquals(0L, frontendRow.get("nodesComplete"));
        assertEquals(1L, frontendRow.get("missingDocsUrl"));
        assertEquals(5, frontendRow.get("minQuestions"));
    }
}
