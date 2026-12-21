package org.example.service;

import org.example.entity.Exercise;
import org.example.entity.ExerciseCompletion;
import org.example.repository.ExerciseCompletionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExerciseCompletionServiceTest {

    @Mock
    private ExerciseCompletionRepository repository;
    @Mock
    private ExerciseService exerciseService;

    @InjectMocks
    private ExerciseCompletionService service;

    @Test
    void complete_createsCompletion() {
        Exercise exercise = new Exercise();
        exercise.setId(5L);
        when(exerciseService.findById(5L)).thenReturn(exercise);
        when(repository.findByExerciseId(5L)).thenReturn(Optional.empty());
        when(repository.save(any(ExerciseCompletion.class))).thenAnswer(i -> i.getArgument(0));

        ExerciseCompletion completion = service.complete(5L, "feito", null);
        assertEquals(5L, completion.getExerciseId());
        assertEquals("feito", completion.getNote());
    }

    @Test
    void complete_updatesExisting() {
        Exercise exercise = new Exercise();
        exercise.setId(5L);
        when(exerciseService.findById(5L)).thenReturn(exercise);
        ExerciseCompletion existing = new ExerciseCompletion();
        existing.setExerciseId(5L);
        existing.setNote("old");
        when(repository.findByExerciseId(5L)).thenReturn(Optional.of(existing));
        when(repository.save(any(ExerciseCompletion.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals("new", service.complete(5L, "new", "url").getNote());
    }

    @Test
    void complete_withNullFieldsPreservesExistingNoteAndUrl() {
        Exercise exercise = new Exercise();
        exercise.setId(5L);
        when(exerciseService.findById(5L)).thenReturn(exercise);
        ExerciseCompletion existing = new ExerciseCompletion();
        existing.setExerciseId(5L);
        existing.setNote("old note");
        existing.setUrl("https://example.com/old");
        when(repository.findByExerciseId(5L)).thenReturn(Optional.of(existing));
        when(repository.save(any(ExerciseCompletion.class))).thenAnswer(i -> i.getArgument(0));

        ExerciseCompletion result = service.complete(5L, null, null);

        assertEquals("old note", result.getNote());
        assertEquals("https://example.com/old", result.getUrl());
    }

    @Test
    void undo_deletesWhenPresent() {
        ExerciseCompletion existing = new ExerciseCompletion();
        when(repository.findByExerciseId(5L)).thenReturn(Optional.of(existing));
        service.undo(5L);
        verify(repository).delete(existing);
    }

    @Test
    void undo_missingDoesNothing() {
        when(repository.findByExerciseId(5L)).thenReturn(Optional.empty());
        service.undo(5L);
        verify(repository, never()).delete(any());
    }

    @Test
    void isCompleted_andCompletedIds() {
        when(repository.existsByExerciseId(5L)).thenReturn(true);
        when(repository.findAll()).thenReturn(List.of(completion(1L), completion(2L)));
        assertTrue(service.isCompleted(5L));
        assertFalse(service.isCompleted(null));
        assertEquals(List.of(1L, 2L), service.completedIds());
    }

    private ExerciseCompletion completion(Long id) {
        ExerciseCompletion c = new ExerciseCompletion();
        c.setExerciseId(id);
        return c;
    }
}
