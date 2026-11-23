package org.example.controller;

import org.example.service.LlmService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/llm")
public class LlmController {

    private final LlmService service;

    public LlmController(LlmService service) {
        this.service = service;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return Map.of("enabled", service.isEnabled());
    }

    @PostMapping("/generate")
    public Map<String, String> generate(@RequestBody(required = false) Map<String, String> body) {
        Map<String, String> b = body == null ? Map.of() : body;
        String prompt = b.getOrDefault("prompt", "");
        return Map.of("result", service.generate(prompt));
    }

    @PostMapping("/summarize")
    public Map<String, String> summarize(@RequestBody(required = false) Map<String, String> body) {
        Map<String, String> b = body == null ? Map.of() : body;
        String text = b.getOrDefault("text", "");
        return Map.of("result", service.summarize(text));
    }

    @PostMapping("/questions")
    public Map<String, String> questions(@RequestBody(required = false) Map<String, String> body) {
        Map<String, String> b = body == null ? Map.of() : body;
        String text = b.getOrDefault("text", "");
        return Map.of("result", service.generateQuestions(text));
    }

    @PostMapping("/ask")
    public Map<String, String> ask(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        String question = b.get("question") == null ? String.valueOf(b.getOrDefault("prompt", "")) : String.valueOf(b.get("question"));
        String context = b.get("context") == null ? "" : String.valueOf(b.get("context"));
        String answer = service.ask(question, context);
        return Map.of("result", answer, "answer", answer);
    }
}
