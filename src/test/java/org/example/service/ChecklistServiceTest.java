package org.example.service;

import org.example.entity.ChecklistItem;
import org.example.repository.ChecklistItemRepository;
import org.junit.jupiter.api.BeforeEach;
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
class ChecklistServiceTest {

    @Mock
    private ChecklistItemRepository repository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ChecklistService service;

    @Test
    void findAll_delegatesToRepository() {
        when(repository.findAll()).thenReturn(List.of());
        assertEquals(0, service.findAll().size());
    }

    @Test
    void create_savesItem() {
        ChecklistItem saved = new ChecklistItem();
        saved.setLabel("Task");
        saved.setTrigger(true);
        when(repository.save(any(ChecklistItem.class))).thenReturn(saved);

        ChecklistItem result = service.create("Task", true);
        assertEquals("Task", result.getLabel());
        assertTrue(result.isTrigger());
        verify(repository).save(any(ChecklistItem.class));
    }

    @Test
    void toggle_flipsCompleted() {
        ChecklistItem item = new ChecklistItem();
        item.setLabel("Task");
        item.setTrigger(false);
        when(repository.findById(1L)).thenReturn(Optional.of(item));
        when(repository.save(any(ChecklistItem.class))).thenReturn(item);

        ChecklistItem result = service.toggle(1L);
        assertTrue(result.isCompleted());
    }

    @Test
    void toggle_triggerItem_dismissesNotification() {
        ChecklistItem item = new ChecklistItem();
        item.setLabel("Task");
        item.setTrigger(true);
        when(repository.findById(1L)).thenReturn(Optional.of(item));
        when(repository.save(any(ChecklistItem.class))).thenReturn(item);

        service.toggle(1L);
        verify(notificationService).dismissActive();
    }

    @Test
    void toggle_missing_throws() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.toggle(99L));
    }

    @Test
    void delete_delegates() {
        service.delete(1L);
        verify(repository).deleteById(1L);
    }
}
