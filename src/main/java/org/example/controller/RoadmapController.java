package org.example.controller;

import org.example.entity.RoadmapItem;
import org.example.service.RoadmapService;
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

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/roadmap")
public class RoadmapController {

    private final RoadmapService service;

    public RoadmapController(RoadmapService service) {
        this.service = service;
    }

    @GetMapping
    public List<RoadmapItem> list(@RequestParam(name = "area", required = false) String area) {
        return service.findAll(area);
    }

    @PostMapping("/items")
    public RoadmapItem create(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        String area = b.get("area") == null ? "BACKEND" : String.valueOf(b.get("area"));
        String title = str(b.get("title")).trim();
        if (title.isBlank()) throw new IllegalArgumentException("title is required");
        double hours = 0;
        try {
            double parsed = Double.parseDouble(String.valueOf(b.getOrDefault("hoursEstimated", 0)));
            if (Double.isFinite(parsed) && parsed >= 0) hours = parsed;
        } catch (NumberFormatException ignored) { }
        Long topicId = null;
        try { if (b.get("topicId") != null) topicId = Long.parseLong(String.valueOf(b.get("topicId"))); } catch (NumberFormatException ignored) { }
        return service.create(area, title, hours, topicId);
    }

    @PutMapping("/items/{id}/progress")
    public RoadmapItem progress(@PathVariable("id") Long id, @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        Double hoursDone = null;
        if (b.get("hoursDone") != null) {
            try {
                double parsed = Double.parseDouble(String.valueOf(b.get("hoursDone")));
                if (Double.isFinite(parsed) && parsed >= 0) hoursDone = parsed;
            } catch (NumberFormatException ignored) { }
        }
        Boolean completed = null;
        if (b.containsKey("completed")) {
            Object c = b.get("completed");
            if (c instanceof Boolean) completed = (Boolean) c;
            else if (c instanceof Number) completed = ((Number) c).intValue() != 0;
            else completed = Boolean.parseBoolean(String.valueOf(c));
        }
        return service.updateProgress(id, hoursDone, completed);
    }

    @GetMapping("/progress")
    public Map<String, Object> progressSummary() {
        return service.progress();
    }

    @PostMapping("/seed-study")
    public Map<String, Object> seedStudy() {
        service.seedStudyRoadmap();
        return Map.of("status", "ok");
    }

    private static String str(Object obj) {
        return obj == null ? "" : String.valueOf(obj);
    }
    @DeleteMapping("/items/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
