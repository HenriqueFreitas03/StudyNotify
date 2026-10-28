package org.example.controller;

import org.example.dto.EmailRequest;
import org.example.service.AsyncEmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmailController.class)
class EmailControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AsyncEmailService emailService;

    @Test
    void sendText_shouldReturnAccepted() throws Exception {
        doNothing().when(emailService).sendEmail(any(), any(), any());

        mockMvc.perform(post("/api/emails/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "to": "test@example.com",
                                    "subject": "Test Subject",
                                    "text": "Test Body"
                                }
                                """))
                .andExpect(status().isAccepted());

        verify(emailService).sendEmail("test@example.com", "Test Subject", "Test Body");
    }

    @Test
    void sendHtml_shouldReturnAccepted() throws Exception {
        doNothing().when(emailService).sendHtmlEmail(any(), any(), any());

        mockMvc.perform(post("/api/emails/html")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "to": "test@example.com",
                                    "subject": "Test Subject",
                                    "htmlContent": "<h1>Hello</h1>"
                                }
                                """))
                .andExpect(status().isAccepted());

        verify(emailService).sendHtmlEmail("test@example.com", "Test Subject", "<h1>Hello</h1>");
    }

    @Test
    void sendTemplate_shouldReturnAccepted() throws Exception {
        doNothing().when(emailService).sendTemplatedEmail(any(), any(), any(), any());

        mockMvc.perform(post("/api/emails/template")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "to": "test@example.com",
                                    "subject": "Welcome",
                                    "templateName": "email/welcome",
                                    "variables": {"name": "John"}
                                }
                                """))
                .andExpect(status().isAccepted());

        verify(emailService).sendTemplatedEmail("test@example.com", "Welcome", "email/welcome", java.util.Map.of("name", "John"));
    }

    @Test
    void sendText_withInvalidRequest_shouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/emails/text")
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
    void sendText_withMissingRequiredFields_shouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/emails/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "subject": "Test"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
}