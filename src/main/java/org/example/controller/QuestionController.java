package org.example.controller;

import org.example.entity.Question;
import org.example.service.QuestionService;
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
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuestionService service;

    public QuestionController(QuestionService service) {
        this.service = service;
    }

    @GetMapping
    public List<Question> list(@RequestParam(name = "topicId", required = false) Long topicId,
                               @RequestParam(name = "category", required = false) String category) {
        return service.findAll(topicId, category);
    }

    @GetMapping("/{id}")
    public Question get(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PostMapping
    public Question create(@RequestBody Map<String, Object> body) {
        Object textObj = body.containsKey("text") ? body.get("text") : body.get("question");
        String text = textObj == null ? "" : String.valueOf(textObj).trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException("text is required");
        }
        List<String> options = toStringList(body.get("options"));
        if (!body.containsKey("correctAnswer") || body.get("correctAnswer") == null) {
            throw new IllegalArgumentException("correctAnswer is required");
        }
        int correctAnswer = parseInt(body.get("correctAnswer"), 0);
        String explanation = asString(body.get("explanation"));
        String category = asString(body.get("category"));
        String difficulty = asString(body.get("difficulty"));
        List<String> tags = toStringList(body.get("tags"));
        String type = asString(body.get("type"));
        String codeSnippet = asString(body.get("codeSnippet"));
        Long topicId = parseLong(body.get("topicId"));
        return service.create(text, options, correctAnswer, explanation, category, difficulty, tags, type, codeSnippet, topicId);
    }

    @PutMapping("/{id}")
    public Question update(@PathVariable("id") Long id, @RequestBody Map<String, Object> body) {
        String text = null;
        if (body.containsKey("text") || body.containsKey("question")) {
            Object t = body.getOrDefault("text", body.get("question"));
            if (t != null) text = String.valueOf(t);
        }
        List<String> options = body.containsKey("options") ? toStringList(body.get("options")) : null;
        Integer correctAnswer = body.containsKey("correctAnswer") ? parseInt(body.get("correctAnswer"), 0) : null;
        Object explanationObj = body.get("explanation");
        String explanation = body.containsKey("explanation") && explanationObj != null ? String.valueOf(explanationObj) : null;
        Object categoryObj = body.get("category");
        String category = body.containsKey("category") && categoryObj != null ? String.valueOf(categoryObj) : null;
        String difficulty = body.containsKey("difficulty") && body.get("difficulty") != null ? String.valueOf(body.get("difficulty")) : null;
        List<String> tags = body.containsKey("tags") ? toStringList(body.get("tags")) : null;
        String type = body.containsKey("type") ? asString(body.get("type")) : null;
        String codeSnippet = body.containsKey("codeSnippet") ? asString(body.get("codeSnippet")) : null;
        Long topicId = body.containsKey("topicId") ? parseLong(body.get("topicId")) : null;
        Boolean clearTopic = body.containsKey("clearTopic") ? Boolean.parseBoolean(String.valueOf(body.get("clearTopic"))) : null;
        return service.update(id, text, options, correctAnswer, explanation, category, difficulty, tags, type, codeSnippet, topicId, clearTopic);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/answer")
    public Map<String, Object> answer(@PathVariable("id") Long id, @RequestBody Map<String, Object> body) {
        int chosen = parseInt(body.get("chosen"), parseInt(body.get("answer"), -1));
        var attempt = service.answer(id, chosen);
        Question q = service.findById(id);
        return Map.of(
                "correct", attempt.isCorrect(),
                "chosen", chosen,
                "correctAnswer", q.getCorrectAnswer(),
                "explanation", q.getExplanation() == null ? "" : q.getExplanation()
        );
    }

    @GetMapping("/quiz")
    public List<Question> quiz(@RequestParam(name = "topicId", required = false) Long topicId,
                               @RequestParam(name = "category", required = false) String category,
                               @RequestParam(name = "onlyWrong", required = false, defaultValue = "false") boolean onlyWrong,
                               @RequestParam(name = "limit", required = false) Integer limit) {
        return service.quiz(topicId, category, onlyWrong, limit);
    }

    @GetMapping("/wrong")
    public List<Question> wrong() {
        return service.wrongQuestions();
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

    private static int parseInt(Object obj, int def) {
        if (obj == null) return def;
        try { return Integer.parseInt(String.valueOf(obj)); } catch (NumberFormatException e) { return def; }
    }

    private static String asString(Object obj) {
        return obj == null ? null : String.valueOf(obj);
    }

    private static Long parseLong(Object obj) {
        if (obj == null) return null;
        try { return Long.parseLong(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }
}
