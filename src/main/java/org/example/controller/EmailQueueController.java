package org.example.controller;

import org.example.dto.EmailRequest;
import org.example.service.EmailQueueService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/emails/queue")
public class EmailQueueController {

    private final EmailQueueService queueService;

    public EmailQueueController(EmailQueueService queueService) {
        this.queueService = queueService;
    }

    @PostMapping("/text")
    public ResponseEntity<Long> enqueueText(@Valid @RequestBody EmailRequest request,
                                            @RequestParam(name = "provider", required = false) String provider,
                                            @RequestParam(name = "scheduledAt", required = false) LocalDateTime scheduledAt) {
        return ResponseEntity.accepted().body(
                queueService.enqueueText(provider, request.to(), request.subject(), request.text(), scheduledAt).getId());
    }

    @PostMapping("/html")
    public ResponseEntity<Long> enqueueHtml(@Valid @RequestBody EmailRequest request,
                                           @RequestParam(name = "provider", required = false) String provider,
                                           @RequestParam(name = "scheduledAt", required = false) LocalDateTime scheduledAt) {
        return ResponseEntity.accepted().body(
                queueService.enqueueHtml(provider, request.to(), request.subject(), request.htmlContent(), scheduledAt).getId());
    }

    @PostMapping("/template")
    public ResponseEntity<Long> enqueueTemplate(@Valid @RequestBody EmailRequest request,
                                                @RequestParam(name = "provider", required = false) String provider,
                                                @RequestParam(name = "scheduledAt", required = false) LocalDateTime scheduledAt) {
        return ResponseEntity.accepted().body(
                queueService.enqueueTemplate(provider, request.to(), request.subject(), request.templateName(), request.variables(), scheduledAt).getId());
    }
}