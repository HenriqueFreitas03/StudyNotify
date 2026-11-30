package org.example.controller;

import org.example.dto.ContentCoverage;
import org.example.service.ContentCoverageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/content")
public class ContentController {

    private final ContentCoverageService service;

    public ContentController(ContentCoverageService service) {
        this.service = service;
    }

    @GetMapping("/coverage")
    public ResponseEntity<List<ContentCoverage>> coverage() {
        List<ContentCoverage> data = service.coverage();
        return ResponseEntity.ok(data == null ? List.of() : data);
    }

    @GetMapping("/gaps")
    public ResponseEntity<List<ContentCoverage>> gaps(@RequestParam(name = "limit", defaultValue = "3") int limit) {
        List<ContentCoverage> data = service.topGaps(limit);
        return ResponseEntity.ok(data == null ? List.of() : data);
    }
}
