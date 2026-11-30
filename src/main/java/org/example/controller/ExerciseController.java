package org.example.controller;

import org.example.entity.Exercise;
import org.example.service.ExerciseService;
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
@RequestMapping("/api/exercises")
public class ExerciseController {

    private final ExerciseService service;

    public ExerciseController(ExerciseService service) {
        this.service = service;
    }

    @GetMapping
    public List<Exercise> list(@RequestParam(name = "topicId", required = false) Long topicId,
                               @RequestParam(name = "difficulty", required = false) String difficulty) {
        return service.findAll(topicId, difficulty);
    }

    @GetMapping("/{id}")
    public Exercise get(@PathVariable("id") Long id) { return service.findById(id); }

    @PostMapping
    public Exercise create(@RequestBody Map<String, Object> body) {
        Object titleObj = body.get("title");
        String title = titleObj == null ? "" : String.valueOf(titleObj).trim();
        if (title.isEmpty()) throw new IllegalArgumentException("title is required");
        String description = body.get("description") == null ? null : String.valueOf(body.get("description"));
        String starterCode = body.get("starterCode") == null ? null : String.valueOf(body.get("starterCode"));
        String solution = body.get("solution") == null ? null : String.valueOf(body.get("solution"));
        String difficulty = body.get("difficulty") == null ? null : String.valueOf(body.get("difficulty"));
        String category = body.get("category") == null ? null : String.valueOf(body.get("category"));
        List<String> tags = toStringList(body.get("tags"));
        Long topicId = parseLong(body.get("topicId"));
        return service.create(title, description, starterCode, solution, difficulty, category, tags, topicId);
    }

    @PutMapping("/{id}")
    public Exercise update(@PathVariable("id") Long id, @RequestBody Map<String, Object> body) {
        String title = null;
        if (body.containsKey("title")) {
            Object t = body.get("title");
            if (t != null) title = String.valueOf(t);
        }
        String description = body.containsKey("description") ? (body.get("description") == null ? null : String.valueOf(body.get("description"))) : null;
        String starterCode = body.containsKey("starterCode") ? (body.get("starterCode") == null ? null : String.valueOf(body.get("starterCode"))) : null;
        String solution = body.containsKey("solution") ? (body.get("solution") == null ? null : String.valueOf(body.get("solution"))) : null;
        String difficulty = body.containsKey("difficulty") ? (body.get("difficulty") == null ? null : String.valueOf(body.get("difficulty"))) : null;
        String category = body.containsKey("category") ? (body.get("category") == null ? null : String.valueOf(body.get("category"))) : null;
        List<String> tags = body.containsKey("tags") ? toStringList(body.get("tags")) : null;
        Long topicId = body.containsKey("topicId") ? parseLong(body.get("topicId")) : null;
        Boolean clearTopic = body.containsKey("clearTopic") ? Boolean.parseBoolean(String.valueOf(body.get("clearTopic"))) : null;
        return service.update(id, title, description, starterCode, solution, difficulty, category, tags, topicId, clearTopic);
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

    private static Long parseLong(Object obj) {
        if (obj == null) return null;
        try { return Long.parseLong(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }
}
