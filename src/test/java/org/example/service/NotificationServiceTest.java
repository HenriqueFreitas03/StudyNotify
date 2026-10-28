package org.example.service;

import org.example.entity.ChecklistItem;
import org.example.repository.ChecklistItemRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@TestPropertySource(properties = {
        "studynotify.notification.interval-ms=30000",
        "studynotify.email.enabled=false"
})
class NotificationServiceTest {

    @Autowired
    private NotificationService service;

    @Autowired
    private ChecklistItemRepository checklistRepository;

    @Test
    void initiallyNoActive() {
        service.dismissActive();
        assertNull(service.getActive());
    }

    @Test
    void tick_createsActiveNotification() {
        service.tick();
        assertNotNull(service.getActive());
    }

    @Test
    void dismissActive_returnsFalseWhenNone() {
        assertFalse(service.dismissActive());
    }

    @Test
    void dismissActive_returnsTrueAndClears() {
        service.tick();
        assertTrue(service.dismissActive());
        assertNull(service.getActive());
    }

    @Test
    void subscribe_returnsEmitter() {
        assertNotNull(service.subscribe());
    }
}
