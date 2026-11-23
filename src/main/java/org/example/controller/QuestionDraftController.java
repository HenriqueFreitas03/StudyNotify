package org.example.controller;

import org.example.entity.QuestionDraft;
import org.example.service.QuestionDraftService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/question-drafts")
public class QuestionDraftController {

    private final QuestionDraftService service;

    public QuestionDraftController(QuestionDraftService service) {
        this.service = service;
    }

    @GetMapping
    public List<QuestionDraft> list(@RequestParam(name = "topicId", required = false) Long topicId,
                                  @RequestParam(name = "status", required = false) String status) {
        return service.findAll(topicId, status);
    }

    @GetMapping("/{id}")
    public QuestionDraft get(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PostMapping("/{id}/approve")
    public org.example.entity.Question approve(@PathVariable("id") Long id) {
        return service.approve(id);
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<Void> reject(@PathVariable("id") Long id) {
        service.reject(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
