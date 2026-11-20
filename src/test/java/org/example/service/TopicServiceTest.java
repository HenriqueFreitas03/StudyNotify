package org.example.service;

import org.example.entity.Topic;
import org.example.repository.TopicRepository;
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
class TopicServiceTest {

    @Mock
    private TopicRepository repository;

    @InjectMocks
    private TopicService service;

    @Test
    void findAll_delegatesToRepository() {
        when(repository.findAll()).thenReturn(List.of());
        assertEquals(0, service.findAll().size());
    }

    @Test
    void create_savesTopic() {
        Topic saved = new Topic();
        saved.setName("Java");
        when(repository.save(any(Topic.class))).thenReturn(saved);

        Topic result = service.create("Java", "desc", "#fff");
        assertEquals("Java", result.getName());
        verify(repository).save(any(Topic.class));
    }

    @Test
    void findById_missing_throws() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.findById(99L));
    }

    @Test
    void delete_delegates() {
        service.delete(1L);
        verify(repository).deleteById(1L);
    }

    @Test
    void count_delegates() {
        when(repository.count()).thenReturn(4L);
        assertEquals(4L, service.count());
    }
}
