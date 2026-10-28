package org.example.controller;

import org.example.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/email-config")
public class EmailConfigController {

    private final NotificationService notificationService;

    public EmailConfigController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getConfig() {
        return ResponseEntity.ok(Map.of(
                "enabled", notificationService.isEmailEnabled(),
                "email", notificationService.getEmailTo()
        ));
    }

    @PostMapping("/toggle")
    public ResponseEntity<Map<String, Object>> toggle(@RequestBody Map<String, Boolean> body) {
        Boolean enabled = body.get("enabled");
        if (enabled != null) {
            notificationService.setEmailEnabled(enabled);
        }
        return ResponseEntity.ok(Map.of(
                "enabled", notificationService.isEmailEnabled(),
                "email", notificationService.getEmailTo()
        ));
    }
}