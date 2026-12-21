package org.example.service;

import org.example.entity.Exercise;
import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.Topic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CuratedContentSeedServiceTest {

    @Mock
    private QuestionService questionService;
    @Mock
    private FlashcardService flashcardService;
    @Mock
    private ExerciseService exerciseService;
    @Mock
    private ContentSeedWriter writer;

    @InjectMocks
    private CuratedContentSeedService service;

    private Topic topic() {
        Topic t = new Topic();
        t.setId(1L);
        t.setName("Java");
        return t;
    }

    private void stubWriter() {
        when(writer.createFlashcard(anyString(), anyString(), anyString(), anyList(), anyLong()))
                .thenReturn(true);
        when(writer.createQuestion(anyString(), anyList(), anyInt(), anyString(), anyString(),
                anyString(), anyList(), anyString(), isNull(), anyLong())).thenReturn(true);
        when(writer.createExercise(anyString(), anyString(), anyString(), anyString(),
                anyString(), anyString(), anyList(), anyLong())).thenReturn(true);
    }

    @Test
    void seedTopic_createsDistributedContent() {
        when(questionService.findAll(anyLong(), isNull())).thenReturn(List.of());
        when(flashcardService.findAll(anyLong())).thenReturn(List.of());
        when(exerciseService.findAll(anyLong(), isNull())).thenReturn(List.of());
        stubWriter();

        int created = service.seedTopic(topic());

        assertEquals(23, created);
        verify(writer, org.mockito.Mockito.times(10))
                .createFlashcard(anyString(), anyString(), anyString(), anyList(), eq(1L));
        verify(writer, org.mockito.Mockito.times(3)).createExercise(anyString(), anyString(), anyString(),
                anyString(), anyString(), anyString(), anyList(), eq(1L));

        ArgumentCaptor<String> difficulty = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<List<String>> options = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<Integer> correct = ArgumentCaptor.forClass(Integer.class);
        verify(writer, org.mockito.Mockito.times(10)).createQuestion(anyString(), options.capture(),
                correct.capture(), anyString(), anyString(), difficulty.capture(), anyList(),
                eq("MULTIPLE_CHOICE"), isNull(), eq(1L));

        List<String> values = difficulty.getAllValues();
        assertTrue(values.contains("EASY"));
        assertTrue(values.contains("MEDIUM"));
        assertTrue(values.contains("HARD"));
        for (int i = 0; i < options.getAllValues().size(); i++) {
            List<String> choice = options.getAllValues().get(i);
            assertEquals(4, choice.size());
            assertTrue(correct.getAllValues().get(i) >= 0 && correct.getAllValues().get(i) < 4);
        }
    }

    @Test
    void seedTopic_isIdempotentByTextFrontAndTitle() {
        Question question = new Question();
        question.setText("O que é um record em Java?");
        Flashcard card = new Flashcard();
        card.setFront("O que é um record em Java?");
        Exercise exercise = new Exercise();
        exercise.setTitle("Record + validação");
        when(questionService.findAll(anyLong(), isNull())).thenReturn(List.of(question));
        when(flashcardService.findAll(anyLong())).thenReturn(List.of(card));
        when(exerciseService.findAll(anyLong(), isNull())).thenReturn(List.of(exercise));
        stubWriter();

        int created = service.seedTopic(topic());

        assertEquals(20, created);
        verify(writer, org.mockito.Mockito.times(9)).createQuestion(anyString(), anyList(), anyInt(),
                anyString(), anyString(), anyString(), anyList(), anyString(), isNull(), eq(1L));
        verify(writer, org.mockito.Mockito.times(9))
                .createFlashcard(anyString(), anyString(), anyString(), anyList(), eq(1L));
        verify(writer, org.mockito.Mockito.times(2)).createExercise(anyString(), anyString(), anyString(),
                anyString(), anyString(), anyString(), anyList(), eq(1L));
    }

    @Test
    void seedTopic_unknownTopicDoesNothing() {
        Topic unknown = new Topic();
        unknown.setId(2L);
        unknown.setName("Desconhecida");
        assertEquals(0, service.seedTopic(unknown));
        verifyNoInteractions(writer);
    }

    @Test
    void seedTopic_resolvesRoadmapNodeTitlesToCuratedCatalog() {
        when(questionService.findAll(anyLong(), isNull())).thenReturn(List.of());
        when(flashcardService.findAll(anyLong())).thenReturn(List.of());
        when(exerciseService.findAll(anyLong(), isNull())).thenReturn(List.of());
        stubWriter();

        Topic node = new Topic();
        node.setId(3L);
        node.setName("HTTP, DNS e redes");

        int created = service.seedTopic(node);

        assertEquals(23, created);
        verify(writer, org.mockito.Mockito.times(10))
                .createFlashcard(anyString(), anyString(), anyString(), anyList(), eq(3L));
        verify(writer, org.mockito.Mockito.times(10)).createQuestion(anyString(), anyList(), anyInt(),
                anyString(), anyString(), anyString(), anyList(), eq("MULTIPLE_CHOICE"), isNull(), eq(3L));
        verify(writer, org.mockito.Mockito.times(3)).createExercise(anyString(), anyString(), anyString(),
                anyString(), anyString(), anyString(), anyList(), eq(3L));
    }

    @Test
    void seedTopic_buildsOptionsWithDistinctAnswers() {
        when(questionService.findAll(anyLong(), isNull())).thenReturn(List.of());
        when(flashcardService.findAll(anyLong())).thenReturn(List.of());
        when(exerciseService.findAll(anyLong(), isNull())).thenReturn(List.of());
        stubWriter();

        service.seedTopic(topic());

        ArgumentCaptor<List<String>> options = ArgumentCaptor.forClass(List.class);
        verify(writer, org.mockito.Mockito.times(10)).createQuestion(anyString(), options.capture(),
                anyInt(), anyString(), anyString(), anyString(), anyList(), anyString(), isNull(), eq(1L));
        for (List<String> choice : options.getAllValues()) {
            assertEquals(4, new ArrayList<>(choice).stream().distinct().count());
        }
    }
}
