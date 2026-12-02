package org.example.service;

import org.example.dto.ContentCoverage;
import org.example.entity.Flashcard;
import org.example.entity.Question;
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

    private ContentCoverageService service;

    @BeforeEach
    void setUp() {
        service = new ContentCoverageService(topicService, questionService, flashcardService,
                summaryService, exerciseService);
        ReflectionTestUtils.setField(service, "minQuestions", 15);
        ReflectionTestUtils.setField(service, "minFlashcards", 10);
        ReflectionTestUtils.setField(service, "minSummaries", 1);
        ReflectionTestUtils.setField(service, "minExercises", 3);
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
}
