package org.example.service;

import org.example.entity.Exercise;
import org.example.entity.Topic;
import org.example.repository.ExerciseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExerciseServiceTest {

    @Mock
    private ExerciseRepository exerciseRepository;
    @Mock
    private TopicService topicService;

    @InjectMocks
    private ExerciseService service;

    @Test
    void findAll_delegates() {
        when(exerciseRepository.findAll()).thenReturn(List.of());
        assertEquals(0, service.findAll(null, null).size());
    }

    @Test
    void findById_missing_throws() {
        when(exerciseRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.findById(99L));
    }

    @Test
    void create_savesExercise() {
        Exercise saved = new Exercise();
        saved.setTitle("E");
        when(exerciseRepository.save(any(Exercise.class))).thenReturn(saved);
        Exercise r = service.create("E", "d", "s", "sol", "EASY", "cat", List.of("t"), null);
        assertEquals("E", r.getTitle());
        verify(exerciseRepository).save(any(Exercise.class));
    }

    @Test
    void delete_delegates() {
        service.delete(1L);
        verify(exerciseRepository).deleteById(1L);
    }
}
