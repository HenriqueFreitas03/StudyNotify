package org.example.controller;

import org.example.entity.Flashcard;
import org.example.service.FlashcardService;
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
@RequestMapping("/api/flashcards")
public class FlashcardController {

    private final FlashcardService service;

    public FlashcardController(FlashcardService service) {
        this.service = service;
    }

    @GetMapping
    public List<Flashcard> list() { return service.findAll(); }

    @GetMapping("/{id}")
    public Flashcard get(@PathVariable("id") Long id) { return service.findById(id); }

    @PostMapping
    public Flashcard create(@RequestBody Map<String, Object> body) {
        String front = String.valueOf(body.getOrDefault("front", "")).trim();
        if (front.isEmpty()) throw new IllegalArgumentException("front is required");
        String back = body.get("back") == null ? "" : String.valueOf(body.get("back"));
        Long topicId = parseLong(body.get("topicId"));
        return service.create(front, back, topicId);
    }

    @PutMapping("/{id}")
    public Flashcard update(@PathVariable("id") Long id, @RequestBody Map<String, Object> body) {
        Object frontObj = body.get("front");
        String front = body.containsKey("front") && frontObj != null ? String.valueOf(frontObj) : null;
        Object backObj = body.get("back");
        String back = body.containsKey("back") && backObj != null ? String.valueOf(backObj) : null;
        Long topicId = body.containsKey("topicId") ? parseLong(body.get("topicId")) : null;
        Boolean clearTopic = body.containsKey("clearTopic") ? Boolean.parseBoolean(String.valueOf(body.get("clearTopic"))) : null;
        return service.update(id, front, back, topicId, clearTopic);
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
