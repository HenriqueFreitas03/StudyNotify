package org.example.controller;

import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.example.repository.RoadmapNodeRepository;
import org.example.repository.RoadmapRepository;
import org.example.repository.SummaryRepository;
import org.example.repository.TopicRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final TopicRepository topicRepository;
    private final SummaryRepository summaryRepository;
    private final RoadmapNodeRepository nodeRepository;
    private final RoadmapRepository roadmapRepository;

    public SearchController(TopicRepository topicRepository,
                            SummaryRepository summaryRepository,
                            RoadmapNodeRepository nodeRepository,
                            RoadmapRepository roadmapRepository) {
        this.topicRepository = topicRepository;
        this.summaryRepository = summaryRepository;
        this.nodeRepository = nodeRepository;
        this.roadmapRepository = roadmapRepository;
    }

    @GetMapping
    public Map<String, Object> search(@RequestParam(name = "q", defaultValue = "") String q) {
        String query = q == null ? "" : q.trim().toLowerCase();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("query", q);
        if (query.length() < 2) {
            out.put("topics", List.of());
            out.put("summaries", List.of());
            out.put("nodes", List.of());
            return out;
        }

        List<Map<String, Object>> topics = new ArrayList<>();
        for (Topic t : topicRepository.findAll()) {
            String hay = ((t.getName() == null ? "" : t.getName()) + " " + (t.getDescription() == null ? "" : t.getDescription())).toLowerCase();
            if (hay.contains(query)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", t.getId());
                m.put("name", t.getName());
                m.put("description", t.getDescription());
                topics.add(m);
            }
            if (topics.size() >= 10) break;
        }

        List<Map<String, Object>> summaries = new ArrayList<>();
        for (Summary s : summaryRepository.findAll()) {
            String hay = ((s.getTitle() == null ? "" : s.getTitle()) + " " + (s.getContent() == null ? "" : s.getContent())).toLowerCase();
            if (hay.contains(query)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", s.getId());
                m.put("title", s.getTitle());
                m.put("topicName", s.getTopic() == null ? null : s.getTopic().getName());
                summaries.add(m);
            }
            if (summaries.size() >= 10) break;
        }

        Map<Long, String> roadmapSlugs = new HashMap<>();
        roadmapRepository.findAll().forEach(r -> roadmapSlugs.put(r.getId(), r.getSlug()));

        List<Map<String, Object>> nodes = new ArrayList<>();
        for (RoadmapNode n : nodeRepository.findAll()) {
            String hay = ((n.getTitle() == null ? "" : n.getTitle()) + " " + (n.getDescription() == null ? "" : n.getDescription())).toLowerCase();
            if (hay.contains(query)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", n.getId());
                m.put("title", n.getTitle());
                m.put("kind", n.getKind());
                m.put("roadmapSlug", n.getRoadmap() == null ? null : roadmapSlugs.get(n.getRoadmap().getId()));
                m.put("summaryId", n.getSummary() == null ? null : n.getSummary().getId());
                m.put("docsUrl", n.getDocsUrl());
                nodes.add(m);
            }
            if (nodes.size() >= 15) break;
        }

        out.put("topics", topics);
        out.put("summaries", summaries);
        out.put("nodes", nodes);
        return out;
    }
}
