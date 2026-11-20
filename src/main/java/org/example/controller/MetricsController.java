package org.example.controller;

import org.example.dto.QuestionMetrics;
import org.example.service.QuestionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/metrics")
public class MetricsController {

    private final QuestionService service;

    public MetricsController(QuestionService service) {
        this.service = service;
    }

    @GetMapping
    public QuestionMetrics get() {
        return service.metrics();
    }
}
