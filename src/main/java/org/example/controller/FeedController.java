package org.example.controller;

import org.example.entity.FeedItem;
import org.example.entity.FeedSource;
import org.example.service.RssIngestionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/feeds")
public class FeedController {

    private final RssIngestionService service;

    public FeedController(RssIngestionService service) {
        this.service = service;
    }

    @GetMapping("/sources")
    public List<FeedSource> listSources() {
        return service.findAllSources();
    }

    @PostMapping("/sources")
    public FeedSource createSource(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        String name = str(b.get("name")).trim();
        String url = str(b.get("url")).trim();
        if (name.isBlank() || url.isBlank()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "name and url are required");
        }
        Long topicId = parseLong(b.get("topicId"));
        return service.createSource(name, url, topicId);
    }

    @DeleteMapping("/sources/{id}")
    public ResponseEntity<Void> deleteSource(@PathVariable("id") Long id) {
        service.deleteSource(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/sources/{id}/fetch")
    public Map<String, Object> fetch(@PathVariable("id") Long id) {
        int created = service.fetch(id);
        return Map.of("created", created);
    }

    @GetMapping("/items")
    public List<FeedItem> listItems() {
        return service.findAllItems();
    }

    @GetMapping("/items/{id}")
    public FeedItem getItem(@PathVariable("id") Long id) {
        return service.findItem(id);
    }

    @PostMapping("/seed-important")
    public Map<String, Object> seedImportant() {
        service.seedImportantSources();
        return Map.of("status", "ok");
    }

    @PostMapping("/seed-study")
    public Map<String, Object> seedStudy() {
        service.seedStudySources();
        return Map.of("status", "ok");
    }

    @PostMapping("/fetch-all")
    public Map<String, Object> fetchAll() {
        int created = service.fetchAll();
        return Map.of("created", created);
    }
    private static String str(Object obj) {
        return obj == null ? "" : String.valueOf(obj);
    }

    private static Long parseLong(Object obj) {
        if (obj == null) return null;
        try { return Long.parseLong(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }
}
