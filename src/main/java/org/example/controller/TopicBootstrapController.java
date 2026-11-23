package org.example.controller;

import org.example.entity.QuestionDraft;
import org.example.service.TopicBootstrapService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class TopicBootstrapController {

    private final TopicBootstrapService service;

    public TopicBootstrapController(TopicBootstrapService service) {
        this.service = service;
    }

    @PostMapping("/api/topics/{id}/bootstrap")
    public List<QuestionDraft> bootstrap(@PathVariable("id") Long id, @RequestBody(required = false) Map<String, Object> body) {
        String url = body == null ? null : (body.get("url") == null ? null : String.valueOf(body.get("url")));
        return service.bootstrap(id, url);
    }
}
