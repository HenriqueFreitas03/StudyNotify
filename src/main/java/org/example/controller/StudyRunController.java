package org.example.controller;

import org.example.entity.StudyRun;
import org.example.service.StudyMethodService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/study-runs")
public class StudyRunController {

    private final StudyMethodService service;

    public StudyRunController(StudyMethodService service) {
        this.service = service;
    }

    @GetMapping
    public List<StudyRun> listRuns() {
        return service.findAllRuns();
    }

    @PostMapping
    public StudyRun startRun(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        Long methodId = b.containsKey("methodId") ? parseLong(b.get("methodId")) : null;
        if (b.containsKey("methodId") && methodId == null) {
            throw new IllegalArgumentException("methodId inválido");
        }
        if (methodId == null) {
            // use first method if available
            var methods = service.findAllMethods();
            if (methods.isEmpty()) throw new IllegalArgumentException("no study method available");
            methodId = methods.get(0).getId();
        }
        Long topicId = b.containsKey("topicId") ? parseLong(b.get("topicId")) : null;
        if (b.containsKey("topicId") && topicId == null) {
            throw new IllegalArgumentException("topicId inválido");
        }
        return service.startRun(methodId, topicId);
    }

    @GetMapping("/{id}")
    public StudyRun getRun(@PathVariable("id") Long id) {
        return service.findRun(id);
    }

    @PostMapping("/{id}/advance")
    public StudyRun advance(@PathVariable("id") Long id) {
        return service.advance(id);
    }

    @PostMapping("/{id}/complete")
    public StudyRun complete(@PathVariable("id") Long id) {
        return service.complete(id);
    }

    @PostMapping("/{id}/pause")
    public StudyRun pause(@PathVariable("id") Long id) {
        return service.pause(id);
    }

    private static Long parseLong(Object obj) {
        if (obj == null) return null;
        try { return Long.parseLong(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }
}
