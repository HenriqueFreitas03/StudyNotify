package org.example.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class AsyncEmailService {

    private final EmailService emailService;

    public AsyncEmailService(EmailService emailService) {
        this.emailService = emailService;
    }

    @Async
    public void sendEmail(String to, String subject, String text) {
        emailService.sendEmail(to, subject, text);
    }

    @Async
    public void sendEmail(String provider, String to, String subject, String text) {
        emailService.sendEmail(provider, to, subject, text);
    }

    @Async
    public void sendHtmlEmail(String to, String subject, String htmlContent) {
        emailService.sendHtmlEmail(to, subject, htmlContent);
    }

    @Async
    public void sendHtmlEmail(String provider, String to, String subject, String htmlContent) {
        emailService.sendHtmlEmail(provider, to, subject, htmlContent);
    }

    @Async
    public void sendTemplatedEmail(String to, String subject, String templateName, Map<String, Object> variables) {
        emailService.sendTemplatedEmail(to, subject, templateName, variables);
    }

    @Async
    public void sendTemplatedEmail(String provider, String to, String subject, String templateName, Map<String, Object> variables) {
        emailService.sendTemplatedEmail(provider, to, subject, templateName, variables);
    }
}