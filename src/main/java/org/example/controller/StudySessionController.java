package org.example.controller;

import org.example.entity.StudySession;
import org.example.service.StudySessionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/study-sessions")
public class StudySessionController {

    private final StudySessionService service;

    public StudySessionController(StudySessionService service) {
        this.service = service;
    }

    @GetMapping
    public List<StudySession> list() { return service.findAll(); }

    @GetMapping("/{id}")
    public StudySession get(@PathVariable("id") Long id) { return service.findById(id); }

    @PostMapping
    public StudySession create(@RequestBody Map<String, Object> body) {
        Long topicId = parseLong(body.get("topicId"));
        LocalDateTime start = parseDateTime(body.get("startTime"));
        LocalDateTime end = parseDateTime(body.get("endTime"));
        Integer duration = body.get("durationMinutes") == null ? null : Integer.parseInt(String.valueOf(body.get("durationMinutes")));
        StudySession.Type type = body.get("type") == null ? StudySession.Type.FOCUS : StudySession.Type.valueOf(String.valueOf(body.get("type")));
        String notes = body.get("notes") == null ? null : String.valueOf(body.get("notes"));
        return service.create(topicId, start, end, duration, type, notes);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/total-focus-minutes")
    public Map<String, Integer> totalFocus() {
        return Map.of("minutes", service.totalFocusMinutes());
    }

    private static Long parseLong(Object obj) {
        if (obj == null) return null;
        try { return Long.parseLong(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }

    private static LocalDateTime parseDateTime(Object obj) {
        if (obj == null) return null;
        String s = String.valueOf(obj).trim();
        if (s.isEmpty()) return null;
        return LocalDateTime.parse(s);
    }
}
