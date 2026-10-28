package org.example.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.example.config.MailSenderRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Map;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final MailSenderRegistry mailSenders;
    private final TemplateEngine templateEngine;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public EmailService(MailSenderRegistry mailSenders, TemplateEngine templateEngine) {
        this.mailSenders = mailSenders;
        this.templateEngine = templateEngine;
    }

    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 1000))
    public void sendEmail(String to, String subject, String text) {
        sendEmail(null, to, subject, text);
    }

    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 1000))
    public void sendEmail(String provider, String to, String subject, String text) {
        JavaMailSender sender = mailSenders.getSender(provider);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        sender.send(message);
    }

    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 1000))
    public void sendHtmlEmail(String to, String subject, String htmlContent) {
        sendHtmlEmail(null, to, subject, htmlContent);
    }

    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 1000))
    public void sendHtmlEmail(String provider, String to, String subject, String htmlContent) {
        try {
            JavaMailSender sender = mailSenders.getSender(provider);
            MimeMessage mimeMessage = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            sender.send(mimeMessage);
        } catch (MessagingException e) {
            throw new IllegalStateException("Failed to send HTML email to " + to, e);
        }
    }

    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 1000))
    public void sendTemplatedEmail(String to, String subject, String templateName, Map<String, Object> variables) {
        sendTemplatedEmail(null, to, subject, templateName, variables);
    }

    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 1000))
    public void sendTemplatedEmail(String provider, String to, String subject, String templateName, Map<String, Object> variables) {
        Context context = new Context();
        if (variables != null) {
            variables.forEach(context::setVariable);
        }
        String html = templateEngine.process(templateName, context);
        sendHtmlEmail(provider, to, subject, html);
    }

    @Recover
    public void recoverSendEmail(Exception e, String to, String subject, String text) {
        log.error("Failed to send email to {} after retries: {}", to, e.getMessage());
    }

    @Recover
    public void recoverSendEmail(Exception e, String provider, String to, String subject, String text) {
        log.error("Failed to send email via {} to {} after retries: {}", provider, to, e.getMessage());
    }

    @Recover
    public void recoverSendHtmlEmail(Exception e, String to, String subject, String htmlContent) {
        log.error("Failed to send HTML email to {} after retries: {}", to, e.getMessage());
    }

    @Recover
    public void recoverSendHtmlEmail(Exception e, String provider, String to, String subject, String htmlContent) {
        log.error("Failed to send HTML email via {} to {} after retries: {}", provider, to, e.getMessage());
    }

    @Recover
    public void recoverSendTemplatedEmail(Exception e, String to, String subject, String templateName, Map<String, Object> variables) {
        log.error("Failed to send templated email to {} after retries: {}", to, e.getMessage());
    }

    @Recover
    public void recoverSendTemplatedEmail(Exception e, String provider, String to, String subject, String templateName, Map<String, Object> variables) {
        log.error("Failed to send templated email via {} to {} after retries: {}", provider, to, e.getMessage());
    }
}