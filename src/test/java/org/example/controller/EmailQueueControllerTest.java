package org.example.controller;

import org.example.dto.EmailRequest;
import org.example.entity.EmailQueue;
import org.example.entity.EmailStatus;
import org.example.service.EmailQueueService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmailQueueController.class)
class EmailQueueControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailQueueService queueService;

    @Test
    void enqueueText_shouldReturnAcceptedWithId() throws Exception {
        EmailQueue queued = new EmailQueue();
        queued.setRecipient("test@example.com");
        queued.setSubject("Test Subject");
        queued.setContentType("TEXT");
        queued.setContent("Test Body");
        java.lang.reflect.Field idField = EmailQueue.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(queued, 1L);

        when(queueService.enqueueText(isNull(), eq("test@example.com"), eq("Test Subject"), eq("Test Body"), isNull()))
                .thenReturn(queued);

        mockMvc.perform(post("/api/emails/queue/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "to": "test@example.com",
                                    "subject": "Test Subject",
                                    "text": "Test Body"
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(content().string("1"));
    }

    @Test
    void enqueueText_withProviderAndScheduledAt_shouldReturnAcceptedWithId() throws Exception {
        EmailQueue queued = new EmailQueue();
        queued.setProvider("sendgrid");
        queued.setScheduledAt(LocalDateTime.now().plusHours(1));
        java.lang.reflect.Field idField = EmailQueue.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(queued, 2L);

        when(queueService.enqueueText(eq("sendgrid"), eq("test@example.com"), eq("Test Subject"), eq("Test Body"), any()))
                .thenReturn(queued);

        mockMvc.perform(post("/api/emails/queue/text")
                        .param("provider", "sendgrid")
                        .param("scheduledAt", "2025-12-31T10:00:00")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "to": "test@example.com",
                                    "subject": "Test Subject",
                                    "text": "Test Body"
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(content().string("2"));
    }

    @Test
    void enqueueHtml_shouldReturnAcceptedWithId() throws Exception {
        EmailQueue queued = new EmailQueue();
        queued.setRecipient("test@example.com");
        queued.setSubject("Test Subject");
        queued.setContentType("HTML");
        queued.setContent("<h1>Hello</h1>");
        java.lang.reflect.Field idField = EmailQueue.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(queued, 3L);

        when(queueService.enqueueHtml(isNull(), eq("test@example.com"), eq("Test Subject"), eq("<h1>Hello</h1>"), isNull()))
                .thenReturn(queued);

        mockMvc.perform(post("/api/emails/queue/html")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "to": "test@example.com",
                                    "subject": "Test Subject",
                                    "htmlContent": "<h1>Hello</h1>"
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(content().string("3"));
    }

    @Test
    void enqueueTemplate_shouldReturnAcceptedWithId() throws Exception {
        EmailQueue queued = new EmailQueue();
        queued.setRecipient("test@example.com");
        queued.setSubject("Welcome");
        queued.setContentType("TEMPLATE");
        queued.setTemplateName("email/welcome");
        queued.setVariablesJson("{\"name\":\"John\"}");
        java.lang.reflect.Field idField = EmailQueue.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(queued, 4L);

        when(queueService.enqueueTemplate(isNull(), eq("test@example.com"), eq("Welcome"), eq("email/welcome"), any(), isNull()))
                .thenReturn(queued);

        mockMvc.perform(post("/api/emails/queue/template")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "to": "test@example.com",
                                    "subject": "Welcome",
                                    "templateName": "email/welcome",
                                    "variables": {"name": "John"}
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(content().string("4"));
    }

    @Test
    void enqueueText_withInvalidRequest_shouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/emails/queue/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "to": "invalid-email",
                                    "subject": "Test",
                                    "text": "Body"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void enqueueText_withMissingRequiredFields_shouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/emails/queue/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "subject": "Test"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
}