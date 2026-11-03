package org.example.controller;

import org.example.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notification-config")
public class NotificationConfigController {

    private final NotificationService service;

    public NotificationConfigController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getConfig() {
        return ResponseEntity.ok(Map.of(
                "enabled", service.isNotificationsEnabled(),
                "time", service.getNotificationTime()
        ));
    }

    @PostMapping("/toggle")
    public ResponseEntity<Map<String, Object>> toggle(@RequestBody Map<String, Boolean> body) {
        Boolean enabled = body.get("enabled");
        if (enabled != null) {
            service.setNotificationsEnabled(enabled);
        }
        return ResponseEntity.ok(Map.of(
                "enabled", service.isNotificationsEnabled(),
                "time", service.getNotificationTime()
        ));
    }

    @PostMapping("/time")
    public ResponseEntity<Map<String, Object>> setTime(@RequestBody Map<String, String> body) {
        String time = body.get("time");
        if (time != null) {
            service.setNotificationTime(time);
        }
        return ResponseEntity.ok(Map.of(
                "enabled", service.isNotificationsEnabled(),
                "time", service.getNotificationTime()
        ));
    }
}