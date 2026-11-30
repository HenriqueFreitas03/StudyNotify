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
}
