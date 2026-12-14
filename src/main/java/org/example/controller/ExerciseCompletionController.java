package org.example.controller;

import org.example.entity.ExerciseCompletion;
import org.example.service.ExerciseCompletionService;
import org.example.service.StudyPlanService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exercises")
public class ExerciseCompletionController {

    private final ExerciseCompletionService completionService;
    private final StudyPlanService planService;

    public ExerciseCompletionController(ExerciseCompletionService completionService, StudyPlanService planService) {
        this.completionService = completionService;
        this.planService = planService;
    }

    @PostMapping("/{id}/complete")
    public Map<String, Object> complete(@PathVariable("id") Long id,
                                        @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        ExerciseCompletion completion = completionService.complete(id, asString(b.get("note")), asString(b.get("url")));
        try { planService.refreshToday(); } catch (Exception ignored) { }
        return toMap(completion);
    }

    @DeleteMapping("/{id}/complete")
    public ResponseEntity<Void> undo(@PathVariable("id") Long id) {
        completionService.undo(id);
        try { planService.refreshToday(); } catch (Exception ignored) { }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/completions")
    public List<Long> completions() {
        return completionService.completedIds();
    }

    private static Map<String, Object> toMap(ExerciseCompletion c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("exerciseId", c.getExerciseId());
        m.put("completedAt", c.getCompletedAt() == null ? null : c.getCompletedAt().toString());
        m.put("note", c.getNote());
        m.put("url", c.getUrl());
        return m;
    }

    private static String asString(Object obj) {
        return obj == null ? null : String.valueOf(obj);
    }
}
