package org.example.controller;

import org.example.entity.Summary;
import org.example.service.IngestionTransformationService;
import org.example.service.LinkIngestionService;
import org.example.service.SiteIngestionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ingestion")
public class ContentIngestionController {

    private final SiteIngestionService service;
    private final LinkIngestionService linkService;
    private final IngestionTransformationService transformationService;

    public ContentIngestionController(SiteIngestionService service, LinkIngestionService linkService,
                                      IngestionTransformationService transformationService) {
        this.service = service;
        this.linkService = linkService;
        this.transformationService = transformationService;
    }

    @PostMapping("/site")
    public Map<String, Object> ingest(@RequestBody(required = false) Map<String, Object> body) throws Exception {
        Map<String, Object> b = body == null ? Map.of() : body;
        String url = b.get("url") == null ? "" : String.valueOf(b.get("url"));
        Long topicId = null;
        if (b.get("topicId") != null) {
            try { topicId = Long.parseLong(String.valueOf(b.get("topicId"))); } catch (NumberFormatException ignored) { }
        }
        Summary s = service.ingest(url, topicId);
        return s == null ? Map.of("status", "feed-ingested") : Map.of("summaryId", s.getId());
    }

    @PostMapping("/link")
    public Map<String, Object> ingestLink(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        String url = b.get("url") == null ? "" : String.valueOf(b.get("url"));
        Long topicId = parseLong(b.get("topicId"));
        String query = b.get("query") == null ? null : String.valueOf(b.get("query"));
        String title = b.get("title") == null ? null : String.valueOf(b.get("title"));
        LinkIngestionService.LinkResult r = linkService.ingest(new LinkIngestionService.LinkRequest(
                url.isBlank() ? null : url, topicId, query, title));
        Map<String, Object> out = new java.util.HashMap<>();
        out.put("success", r.success());
        out.put("status", r.status());
        if (r.summaryId() != null) out.put("summaryId", r.summaryId());
        if (r.sourceUrl() != null) out.put("sourceUrl", r.sourceUrl());
        if (r.error() != null) out.put("error", r.error());
        return out;
    }

    @PostMapping("/links")
    public Map<String, Object> ingestLinks(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        List<LinkIngestionService.LinkRequest> requests = new ArrayList<>();
        Object items = b.get("items");
        if (items instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m) {
                    requests.add(toRequest(m));
                }
            }
        } else if (b.get("url") != null || b.get("urls") instanceof List<?>) {
            Object urls = b.get("urls");
            if (urls instanceof List<?> list) {
                Long topicId = parseLong(b.get("topicId"));
                String query = b.get("query") == null ? null : String.valueOf(b.get("query"));
                for (Object u : list) {
                    requests.add(new LinkIngestionService.LinkRequest(String.valueOf(u), topicId, query, null));
                }
            } else {
                requests.add(toRequest(b));
            }
        }
        List<Map<String, Object>> results = new ArrayList<>();
        for (LinkIngestionService.LinkResult r : linkService.ingestAll(requests)) {
            Map<String, Object> out = new java.util.HashMap<>();
            out.put("success", r.success());
            out.put("status", r.status());
            if (r.summaryId() != null) out.put("summaryId", r.summaryId());
            if (r.sourceUrl() != null) out.put("sourceUrl", r.sourceUrl());
            if (r.error() != null) out.put("error", r.error());
            results.add(out);
        }
        return Map.of("results", results, "total", results.size());
    }

    @GetMapping("/summaries")
    public Map<String, Object> summaries(@org.springframework.web.bind.annotation.RequestParam(name = "status", required = false) String status) {
        List<Summary> summaries = transformationService.findSummaries(status);
        return Map.of("summaries", summaries, "total", summaries.size());
    }

    @PostMapping("/summaries/{id}/review")
    public Map<String, Object> review(@PathVariable("id") Long id) {
        Summary s = transformationService.review(id);
        return Map.of("id", s.getId(), "status", s.getProcessingStatus());
    }

    private LinkIngestionService.LinkRequest toRequest(Map<?, ?> m) {
        String url = m.get("url") == null ? null : String.valueOf(m.get("url"));
        if (url != null && url.isBlank()) url = null;
        Long topicId = parseLong(m.get("topicId"));
        String query = m.get("query") == null ? null : String.valueOf(m.get("query"));
        String title = m.get("title") == null ? null : String.valueOf(m.get("title"));
        return new LinkIngestionService.LinkRequest(url, topicId, query, title);
    }

    private static Long parseLong(Object obj) {
        if (obj == null) return null;
        try { return Long.parseLong(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("status", "error", "error", e.getMessage()));
    }
}

