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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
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
    public List<Flashcard> list(@RequestParam(name = "topicId", required = false) Long topicId) { return service.findAll(topicId); }

    @GetMapping("/due")
    public List<Flashcard> due(@RequestParam(name = "topicId", required = false) Long topicId) {
        return service.findDue(topicId);
    }

    @GetMapping("/{id}")
    public Flashcard get(@PathVariable("id") Long id) { return service.findById(id); }

    @PostMapping
    public Flashcard create(@RequestBody Map<String, Object> body) {
        Object frontObj = body.get("front");
        String front = frontObj == null ? "" : String.valueOf(frontObj).trim();
        if (front.isEmpty()) throw new IllegalArgumentException("front is required");
        String back = asString(body.get("back"));
        if (back == null) back = "";
        String difficulty = asString(body.get("difficulty"));
        List<String> tags = toStringList(body.get("tags"));
        Long topicId = parseLong(body.get("topicId"));
        return service.create(front, back, difficulty, tags, topicId);
    }

    @PutMapping("/{id}")
    public Flashcard update(@PathVariable("id") Long id, @RequestBody Map<String, Object> body) {
        Object frontObj = body.get("front");
        String front = body.containsKey("front") && frontObj != null ? String.valueOf(frontObj) : null;
        Object backObj = body.get("back");
        String back = body.containsKey("back") && backObj != null ? String.valueOf(backObj) : null;
        String difficulty = body.containsKey("difficulty") && body.get("difficulty") != null ? String.valueOf(body.get("difficulty")) : null;
        List<String> tags = body.containsKey("tags") ? toStringList(body.get("tags")) : null;
        Long topicId = body.containsKey("topicId") ? parseLong(body.get("topicId")) : null;
        Boolean clearTopic = body.containsKey("clearTopic") ? Boolean.parseBoolean(String.valueOf(body.get("clearTopic"))) : null;
        return service.update(id, front, back, difficulty, tags, topicId, clearTopic);
    }

    @PostMapping("/{id}/review")
    public Flashcard review(@PathVariable("id") Long id, @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        int quality = 3;
        Object q = b.get("quality");
        if (q == null) q = b.get("grade");
        if (q != null) {
            try { quality = Integer.parseInt(String.valueOf(q)); } catch (NumberFormatException ignored) {}
        }
        return service.review(id, quality);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @SuppressWarnings("unchecked")
    private static List<String> toStringList(Object obj) {
        if (obj == null) return null;
        if (obj instanceof List<?> list) {
            List<String> out = new ArrayList<>();
            for (Object o : list) out.add(String.valueOf(o));
            return out;
        }
        return List.of(String.valueOf(obj));
    }

    private static String asString(Object obj) {
        return obj == null ? null : String.valueOf(obj);
    }

    private static Long parseLong(Object obj) {
        if (obj == null) return null;
        try { return Long.parseLong(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }
}
