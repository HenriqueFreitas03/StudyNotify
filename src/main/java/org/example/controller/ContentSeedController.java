package org.example.controller;

import org.example.service.ComprehensiveContentSeedService;
import org.example.service.RssIngestionService;
import org.example.service.StudyContentSeedService;
import org.example.service.TopicBootstrapService;
import org.example.service.TopicService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/content")
public class ContentSeedController {

    private final StudyContentSeedService seedService;
    private final ComprehensiveContentSeedService comprehensiveSeedService;
    private final RssIngestionService rssService;
    private final TopicBootstrapService bootstrapService;
    private final TopicService topicService;

    public ContentSeedController(StudyContentSeedService seedService,
                                  ComprehensiveContentSeedService comprehensiveSeedService,
                                  RssIngestionService rssService,
                                  TopicBootstrapService bootstrapService,
                                  TopicService topicService) {
        this.seedService = seedService;
        this.comprehensiveSeedService = comprehensiveSeedService;
        this.rssService = rssService;
        this.bootstrapService = bootstrapService;
        this.topicService = topicService;
    }

    @PostMapping("/seed")
    public Map<String, Object> seed() {
        seedService.seedAll();
        return Map.of("status", "ok");
    }

    @PostMapping("/seed/{topicId}")
    public Map<String, Object> seedTopic(@PathVariable("topicId") Long topicId) {
        seedService.seedTopic(topicService.findById(topicId));
        return Map.of("status", "ok");
    }

    @PostMapping("/seed-comprehensive")
    public Map<String, Object> seedComprehensive() {
        comprehensiveSeedService.seedAll();
        return Map.of("status", "ok");
    }

    @PostMapping("/seed-comprehensive/{topicId}")
    public Map<String, Object> seedComprehensiveTopic(@PathVariable("topicId") Long topicId) {
        comprehensiveSeedService.seedTopic(topicService.findById(topicId));
        return Map.of("status", "ok");
    }

    @PostMapping("/ingest-all")
    public Map<String, Object> ingestAll() {
        int created = 0;
        java.util.List<String> errors = new java.util.ArrayList<>();
        try { rssService.seedStudySources(); } catch (Exception e) { errors.add("seedStudySources: " + e.getMessage()); }
        try { rssService.seedImportantSources(); } catch (Exception e) { errors.add("seedImportantSources: " + e.getMessage()); }
        try { created = rssService.fetchAll(); } catch (Exception e) { errors.add("fetchAll: " + e.getMessage()); }
        try { seedService.seedAll(); } catch (Exception e) { errors.add("seedAll: " + e.getMessage()); }
        int drafts = 0;
        List<org.example.entity.Topic> topics = topicService.findAll();
        if (topics != null) {
            for (var t : topics) {
                try {
                    var d = bootstrapService.bootstrap(t.getId(), null);
                    drafts += (d == null ? 0 : d.size());
                } catch (Exception e) { errors.add("bootstrap " + t.getId() + ": " + e.getMessage()); }
            }
        }
        java.util.Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("status", errors.isEmpty() ? "ok" : "partial");
        result.put("feedsCreated", created);
        result.put("drafts", drafts);
        if (!errors.isEmpty()) result.put("errors", errors);
        return result;
    }
}
