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
    public Map<String, String> generate(@RequestBody Map<String, String> body) {
        String prompt = body.getOrDefault("prompt", "");
        return Map.of("result", service.generate(prompt));
    }

    @PostMapping("/summarize")
    public Map<String, String> summarize(@RequestBody Map<String, String> body) {
        String text = body.getOrDefault("text", "");
        return Map.of("result", service.summarize(text));
    }

    @PostMapping("/questions")
    public Map<String, String> questions(@RequestBody Map<String, String> body) {
        String text = body.getOrDefault("text", "");
        return Map.of("result", service.generateQuestions(text));
    }
}
