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

    private String ccsContent() {
        return "## Visao geral\n\n## Conceitos-chave\n\n## Funcionamento interno\n\n## Exemplo pratico\n\n"
                + "## Boas praticas\n\n## Erros comuns\n\n## Pontos-chave de revisao\n\n## Referencias\n";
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

        when(questionService.findAll(1L, null)).thenReturn(Collections.nCopies(5, new Question()));
        when(flashcardService.findAll(1L)).thenReturn(Collections.nCopies(3, new Flashcard()));
        when(exerciseService.findAll(1L, null)).thenReturn(Collections.nCopies(1, new org.example.entity.Exercise()));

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

        when(questionService.findAll(1L, null)).thenReturn(Collections.nCopies(2, new Question()));
        when(flashcardService.findAll(1L)).thenReturn(Collections.emptyList());
        when(exerciseService.findAll(1L, null)).thenReturn(Collections.emptyList());

        NodeCoverage coverage = nodeService.coverageOf(nodeWith(topic, summary));
        assertFalse(coverage.complete());
        assertTrue(coverage.missing().contains("resumo CCS"));
        assertTrue(coverage.missing().contains("questões<5"));
        assertTrue(coverage.missing().contains("flashcards<3"));
        assertTrue(coverage.missing().contains("exercícios<1"));
    }
}
