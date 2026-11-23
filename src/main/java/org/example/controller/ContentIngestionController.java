package org.example.controller;

import org.example.entity.Summary;
import org.example.service.SiteIngestionService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/ingestion")
public class ContentIngestionController {

    private final SiteIngestionService service;

    public ContentIngestionController(SiteIngestionService service) {
        this.service = service;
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
}
