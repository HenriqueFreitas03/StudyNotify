package org.example.controller;

import org.example.dto.EmailRequest;
import org.example.service.AsyncEmailService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/emails")
public class EmailController {

    private final AsyncEmailService emailService;

    public EmailController(AsyncEmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping("/text")
    public ResponseEntity<Void> sendText(@Valid @RequestBody EmailRequest request) {
        emailService.sendEmail(request.to(), request.subject(), request.text());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/html")
    public ResponseEntity<Void> sendHtml(@Valid @RequestBody EmailRequest request) {
        emailService.sendHtmlEmail(request.to(), request.subject(), request.htmlContent());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/template")
    public ResponseEntity<Void> sendTemplate(@Valid @RequestBody EmailRequest request) {
        emailService.sendTemplatedEmail(request.to(), request.subject(), request.templateName(), request.variables());
        return ResponseEntity.accepted().build();
    }
}