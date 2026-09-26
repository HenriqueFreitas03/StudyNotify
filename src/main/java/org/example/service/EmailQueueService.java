package org.example.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.entity.EmailQueue;
import org.example.entity.EmailStatus;
import org.example.repository.EmailQueueRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class EmailQueueService {

    private static final Logger log = LoggerFactory.getLogger(EmailQueueService.class);

    private final EmailQueueRepository repository;
    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    public EmailQueueService(EmailQueueRepository repository, EmailService emailService, ObjectMapper objectMapper) {
        this.repository = repository;
        this.emailService = emailService;
        this.objectMapper = objectMapper;
    }

    public EmailQueue enqueueText(String to, String subject, String text) {
        return enqueueText(null, to, subject, text);
    }

    public EmailQueue enqueueText(String provider, String to, String subject, String text) {
        return enqueueText(provider, to, subject, text, null);
    }

    public EmailQueue enqueueText(String provider, String to, String subject, String text, java.time.LocalDateTime scheduledAt) {
        EmailQueue q = new EmailQueue();
        q.setProvider(provider);
        q.setRecipient(to);
        q.setSubject(subject);
        q.setContentType("TEXT");
        q.setContent(text);
        q.setScheduledAt(scheduledAt);
        return repository.save(q);
    }

    public EmailQueue enqueueHtml(String to, String subject, String html) {
        return enqueueHtml(null, to, subject, html);
    }

    public EmailQueue enqueueHtml(String provider, String to, String subject, String html) {
        return enqueueHtml(provider, to, subject, html, null);
    }

    public EmailQueue enqueueHtml(String provider, String to, String subject, String html, java.time.LocalDateTime scheduledAt) {
        EmailQueue q = new EmailQueue();
        q.setProvider(provider);
        q.setRecipient(to);
        q.setSubject(subject);
        q.setContentType("HTML");
        q.setContent(html);
        q.setScheduledAt(scheduledAt);
        return repository.save(q);
    }

    public EmailQueue enqueueTemplate(String to, String subject, String templateName, Map<String, Object> variables) {
        return enqueueTemplate(null, to, subject, templateName, variables);
    }

    public EmailQueue enqueueTemplate(String provider, String to, String subject, String templateName, Map<String, Object> variables) {
        return enqueueTemplate(provider, to, subject, templateName, variables, null);
    }

    public EmailQueue enqueueTemplate(String provider, String to, String subject, String templateName, Map<String, Object> variables, java.time.LocalDateTime scheduledAt) {
        EmailQueue q = new EmailQueue();
        q.setProvider(provider);
        q.setRecipient(to);
        q.setSubject(subject);
        q.setContentType("TEMPLATE");
        q.setTemplateName(templateName);
        q.setScheduledAt(scheduledAt);
        try {
            q.setVariablesJson(objectMapper.writeValueAsString(variables));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize variables", e);
        }
        return repository.save(q);
    }

    @Transactional
    public void processPending() {
        List<EmailQueue> pending = repository.findByStatus(EmailStatus.PENDING);
        LocalDateTime now = LocalDateTime.now();
        for (EmailQueue item : pending) {
            if (item.getScheduledAt() != null && item.getScheduledAt().isAfter(now)) {
                continue;
            }
            item.setAttempts(item.getAttempts() + 1);
            try {
                switch (item.getContentType()) {
                    case "TEXT" -> emailService.sendEmail(item.getProvider(), item.getRecipient(), item.getSubject(), item.getContent());
                    case "HTML" -> emailService.sendHtmlEmail(item.getProvider(), item.getRecipient(), item.getSubject(), item.getContent());
                    case "TEMPLATE" -> {
                        Map<String, Object> vars = item.getVariablesJson() == null
                                ? Map.of()
                                : objectMapper.readValue(item.getVariablesJson(), Map.class);
                        emailService.sendTemplatedEmail(item.getProvider(), item.getRecipient(), item.getSubject(), item.getTemplateName(), vars);
                    }
                    default -> throw new IllegalArgumentException("Unknown content type: " + item.getContentType());
                }
                item.setStatus(EmailStatus.SENT);
                item.setSentAt(LocalDateTime.now());
            } catch (Exception e) {
                item.setStatus(EmailStatus.FAILED);
                item.setLastError(e.getMessage());
                log.error("Failed to process queued email {}: {}", item.getId(), e.getMessage());
            }
            repository.save(item);
        }
    }
}