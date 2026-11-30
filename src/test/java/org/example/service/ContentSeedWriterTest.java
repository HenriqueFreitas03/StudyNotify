package org.example.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
class ContentSeedWriterTest {

    @Mock
    private QuestionService questionService;
    @Mock
    private FlashcardService flashcardService;
    @Mock
    private ExerciseService exerciseService;

    @InjectMocks
    private ContentSeedWriter writer;

    @Test
    void createQuestion_returnsTrueOnSuccess() {
        assertTrue(writer.createQuestion("Q", List.of("a", "b"), 0, "exp", "cat", 1L));
    }

    @Test
    void createQuestion_returnsFalseOnDuplicate() {
        doThrow(new DataIntegrityViolationException("duplicate"))
                .when(questionService).create(anyString(), anyList(), anyInt(), anyString(),
                        anyString(), any(Long.class));
        assertFalse(writer.createQuestion("Q", List.of("a", "b"), 0, "exp", "cat", 1L));
    }
}
