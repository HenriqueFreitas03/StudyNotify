package org.example.controller;

import org.example.service.ArticleExtractorService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/articles")
public class ArticleController {

    private final ArticleExtractorService service;

    public ArticleController(ArticleExtractorService service) {
        this.service = service;
    }

    @PostMapping("/extract")
    public Map<String, String> extract(@RequestBody Map<String, String> body) throws Exception {
        String url = body.getOrDefault("url", "");
        return Map.of("text", service.extract(url));
    }
}
