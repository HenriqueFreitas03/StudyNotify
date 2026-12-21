package org.example.service;

import org.example.entity.Question;
import org.example.entity.QuestionAttempt;
import org.example.entity.Topic;
import org.example.repository.QuestionAttemptRepository;
import org.example.repository.QuestionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionServiceTest {

    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private QuestionAttemptRepository attemptRepository;
    @Mock
    private TopicService topicService;

    @InjectMocks
    private QuestionService service;

    @Test
    void findAll_delegates() {
        when(questionRepository.findAll()).thenReturn(List.of());
        assertEquals(0, service.findAll(null, null).size());
    }

    @Test
    void create_savesQuestion() {
        Question saved = new Question();
        saved.setText("Q");
        when(questionRepository.save(any(Question.class))).thenReturn(saved);
        Question r = service.create("Q", List.of("a", "b"), 0, "exp", "cat", null);
        assertEquals("Q", r.getText());
        verify(questionRepository).save(any(Question.class));
    }

    @Test
    void create_rejectsCorrectAnswerOutOfRange() {
        assertThrows(IllegalArgumentException.class,
                () -> service.create("Q", List.of("a", "b"), 99, "exp", "cat", null));
    }

    @Test
    void answer_rejectsChosenOptionOutOfRange() {
        Question q = new Question();
        q.setOptions(List.of("a", "b"));
        q.setCorrectAnswer(0);
        when(questionRepository.findById(1L)).thenReturn(Optional.of(q));
        assertThrows(IllegalArgumentException.class, () -> service.answer(1L, -1));
    }

    @Test
    void findById_missing_throws() {
        when(questionRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.findById(99L));
    }

    @Test
    void answer_correct() {
        Question q = new Question();
        q.setText("Q");
        q.setCorrectAnswer(1);
        when(questionRepository.findById(1L)).thenReturn(Optional.of(q));
        QuestionAttempt saved = new QuestionAttempt();
        saved.setCorrect(true);
        when(attemptRepository.save(any(QuestionAttempt.class))).thenReturn(saved);
        QuestionAttempt a = service.answer(1L, 1);
        assertTrue(a.isCorrect());
    }

    @Test
    void answer_wrong() {
        Question q = new Question();
        q.setText("Q");
        q.setCorrectAnswer(1);
        when(questionRepository.findById(1L)).thenReturn(Optional.of(q));
        QuestionAttempt saved = new QuestionAttempt();
        saved.setCorrect(false);
        when(attemptRepository.save(any(QuestionAttempt.class))).thenReturn(saved);
        QuestionAttempt a = service.answer(1L, 0);
        assertFalse(a.isCorrect());
    }

    @Test
    void delete_delegates() {
        service.delete(1L);
        verify(questionRepository).deleteById(1L);
    }
}
