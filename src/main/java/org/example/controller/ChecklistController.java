package org.example.controller;

import org.example.entity.ChecklistItem;
import org.example.service.ChecklistService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/checklist")
public class ChecklistController {

    private final ChecklistService service;

    public ChecklistController(ChecklistService service) {
        this.service = service;
    }

    @GetMapping
    public List<ChecklistItem> list() {
        return service.findAll();
    }

    @PostMapping
    public ChecklistItem create(@RequestBody Map<String, Object> body) {
        String label = String.valueOf(body.getOrDefault("label", "")).trim();
        boolean trigger = Boolean.parseBoolean(String.valueOf(body.getOrDefault("trigger", "false")));
        return service.create(label, trigger);
    }

    @PutMapping("/{id}/toggle")
    public ChecklistItem toggle(@PathVariable("id") Long id) {
        return service.toggle(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}