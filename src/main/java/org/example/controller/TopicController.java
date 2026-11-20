package org.example.controller;

import org.example.entity.Topic;
import org.example.service.TopicService;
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
@RequestMapping("/api/topics")
public class TopicController {

    private final TopicService service;

    public TopicController(TopicService service) {
        this.service = service;
    }

    @GetMapping
    public List<Topic> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Topic get(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PostMapping
    public Topic create(@RequestBody Map<String, Object> body) {
        String name = String.valueOf(body.getOrDefault("name", "")).trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("name is required");
        }
        String description = body.get("description") == null ? null : String.valueOf(body.get("description"));
        String color = body.get("color") == null ? null : String.valueOf(body.get("color"));
        return service.create(name, description, color);
    }

    @PutMapping("/{id}")
    public Topic update(@PathVariable("id") Long id, @RequestBody Map<String, Object> body) {
        String name = body.containsKey("name") ? String.valueOf(body.get("name")) : null;
        String description = body.containsKey("description") ? String.valueOf(body.get("description")) : null;
        String color = body.containsKey("color") ? String.valueOf(body.get("color")) : null;
        return service.update(id, name, description, color);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
