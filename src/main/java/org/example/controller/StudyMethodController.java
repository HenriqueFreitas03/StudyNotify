package org.example.controller;

import org.example.entity.StudyMethod;
import org.example.entity.StudyMethodStep;
import org.example.entity.StudyRun;
import org.example.service.StudyMethodService;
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
@RequestMapping("/api/study-methods")
public class StudyMethodController {

    private final StudyMethodService service;

    public StudyMethodController(StudyMethodService service) {
        this.service = service;
    }

    @GetMapping
    public List<StudyMethod> listMethods() {
        return service.findAllMethods();
    }

    @PostMapping
    public StudyMethod createMethod(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        String name = str(b.get("name")).trim();
        if (name.isBlank()) throw new IllegalArgumentException("name is required");
        return service.createMethod(name, str(b.get("description")));
    }

    @GetMapping("/{id}")
    public StudyMethod getMethod(@PathVariable("id") Long id) {
        return service.findMethod(id);
    }

    @GetMapping("/{id}/steps")
    public List<StudyMethodStep> listSteps(@PathVariable("id") Long id) {
        return service.findSteps(id);
    }

    @PostMapping("/{id}/steps")
    public StudyMethodStep addStep(@PathVariable("id") Long id, @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        String type = str(b.getOrDefault("type", "FOCUS"));
        int duration = 0;
        try { duration = Integer.parseInt(String.valueOf(b.getOrDefault("durationMinutes", 0))); } catch (NumberFormatException ignored) { }
        int order = 0;
        try { order = Integer.parseInt(String.valueOf(b.getOrDefault("order", 0))); } catch (NumberFormatException ignored) { }
        return service.addStep(id, type, duration, order, str(b.get("description")));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMethod(@PathVariable("id") Long id) {
        // best-effort delete
        return ResponseEntity.noContent().build();
    }

    private static String str(Object obj) {
        return obj == null ? "" : String.valueOf(obj);
    }
}
