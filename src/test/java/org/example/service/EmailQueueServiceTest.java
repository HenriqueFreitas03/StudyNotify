package org.example.service;

import org.example.entity.EmailQueue;
import org.example.entity.EmailStatus;
import org.example.repository.EmailQueueRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@SpringBootTest
class EmailQueueServiceTest {

    @Autowired
    private EmailQueueService queueService;

    @Autowired
    private EmailQueueRepository repository;

    @MockBean
    private EmailService emailService;

    @Test
    void enqueueText_persistsPending() {
        EmailQueue q = queueService.enqueueText("p", "a@b.com", "subj", "body");
        assertNotNull(q.getId());
        assertEquals(EmailStatus.PENDING, q.getStatus());
        assertEquals("TEXT", q.getContentType());
    }

    @Test
    void processPending_sendsAndMarksSent() {
        EmailQueue q = queueService.enqueueText("a@b.com", "subj", "body");
        queueService.processPending();
        EmailQueue reloaded = repository.findById(q.getId()).orElseThrow();
        assertEquals(EmailStatus.SENT, reloaded.getStatus());
        assertNotNull(reloaded.getSentAt());
        verify(emailService).sendEmail(any(), anyString(), anyString(), anyString());
    }

    @Test
    void processPending_futureScheduled_skips() {
        EmailQueue q = queueService.enqueueText(null, "a@b.com", "subj", "body", LocalDateTime.now().plusDays(1));
        queueService.processPending();
        EmailQueue reloaded = repository.findById(q.getId()).orElseThrow();
        assertEquals(EmailStatus.PENDING, reloaded.getStatus());
    }

    @Test
    void processPending_failure_marksFailed() {
        doThrow(new RuntimeException("boom")).when(emailService).sendEmail(any(), anyString(), anyString(), anyString());
        EmailQueue q = queueService.enqueueText("a@b.com", "subj", "body");
        queueService.processPending();
        EmailQueue reloaded = repository.findById(q.getId()).orElseThrow();
        assertEquals(EmailStatus.FAILED, reloaded.getStatus());
        assertEquals("boom", reloaded.getLastError());
    }
}
