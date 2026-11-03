package org.example.controller;

import org.example.service.NotificationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return service.subscribe();
    }

    @PostMapping("/dismiss")
    public ResponseEntity<Void> dismiss() {
        service.dismissActive();
        return ResponseEntity.ok().build();
    }

    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> config() {
        return ResponseEntity.ok(Map.of(
                "enabled", service.isNotificationsEnabled(),
                "time", service.getNotificationTime()
        ));
    }

    @PostMapping("/toggle")
    public ResponseEntity<Map<String, Object>> toggle(@RequestBody(required = false) Map<String, Object> body) {
        if (body != null && body.get("enabled") != null) {
            service.setNotificationsEnabled(Boolean.parseBoolean(String.valueOf(body.get("enabled"))));
        } else {
            service.setNotificationsEnabled(!service.isNotificationsEnabled());
        }
        return ResponseEntity.ok(Map.of(
                "enabled", service.isNotificationsEnabled(),
                "time", service.getNotificationTime()
        ));
    }

    @PostMapping("/time")
    public ResponseEntity<Map<String, Object>> time(@RequestBody Map<String, Object> body) {
        Object t = body.get("time");
        if (t == null) t = body.get("notificationTime");
        if (t != null) service.setNotificationTime(String.valueOf(t));
        return ResponseEntity.ok(Map.of(
                "enabled", service.isNotificationsEnabled(),
                "time", service.getNotificationTime()
        ));
    }
}