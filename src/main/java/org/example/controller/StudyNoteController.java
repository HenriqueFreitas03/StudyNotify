package org.example.controller;

import org.example.entity.StudyNote;
import org.example.service.StudyNoteService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notes")
public class StudyNoteController {

    private final StudyNoteService service;

    public StudyNoteController(StudyNoteService service) {
        this.service = service;
    }

    @GetMapping
    public List<StudyNote> list() { return service.findAll(); }

    @GetMapping("/{id}")
    public StudyNote get(@PathVariable("id") Long id) { return service.findById(id); }

    @PostMapping
    public StudyNote create(@RequestBody Map<String, Object> body) {
        String title = String.valueOf(body.getOrDefault("title", "")).trim();
        if (title.isEmpty()) throw new IllegalArgumentException("title is required");
        String content = body.get("content") == null ? "" : String.valueOf(body.get("content"));
        Long topicId = parseLong(body.get("topicId"));
        return service.create(title, content, topicId);
    }

    @PutMapping("/{id}")
    public StudyNote update(@PathVariable("id") Long id, @RequestBody Map<String, Object> body) {
        Object titleObj = body.get("title");
        String title = body.containsKey("title") && titleObj != null ? String.valueOf(titleObj) : null;
        Object contentObj = body.get("content");
        String content = body.containsKey("content") && contentObj != null ? String.valueOf(contentObj) : null;
        Long topicId = body.containsKey("topicId") ? parseLong(body.get("topicId")) : null;
        Boolean clearTopic = body.containsKey("clearTopic") ? Boolean.parseBoolean(String.valueOf(body.get("clearTopic"))) : null;
        return service.update(id, title, content, topicId, clearTopic);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static Long parseLong(Object obj) {
        if (obj == null) return null;
        try { return Long.parseLong(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }
}
