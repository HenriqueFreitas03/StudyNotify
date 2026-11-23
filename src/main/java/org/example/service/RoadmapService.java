package org.example.service;

import org.example.entity.RoadmapItem;
import org.example.entity.Topic;
import org.example.repository.RoadmapItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RoadmapService {

    private final RoadmapItemRepository repository;
    private final TopicService topicService;

    public RoadmapService(RoadmapItemRepository repository, TopicService topicService) {
        this.repository = repository;
        this.topicService = topicService;
    }

    @PostConstruct
    @Transactional
    public void seed() {
        if (repository.count() == 0) {
            create("BACKEND", "Java/Spring Boot fundamentos", 40, null);
            create("BACKEND", "APIs REST + JPA/H2", 30, null);
            create("BACKEND", "Testes (JUnit/Mockito)", 20, null);
            create("BACKEND", "Seguranca e deploy", 20, null);
            create("FRONTEND", "React + TypeScript base", 30, null);
            create("FRONTEND", "Integracao com API", 20, null);
            create("FRONTEND", "UI/UX e acessibilidade", 20, null);
            create("FRONTEND", "Build e deploy", 10, null);
        }
        seedStudyRoadmap();
    }

    public List<RoadmapItem> findAll(String area) {
        if (area != null && !area.isBlank()) {
            return repository.findByAreaIgnoreCase(area.trim());
        }
        return repository.findAll();
    }

    public RoadmapItem findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("RoadmapItem not found: " + id));
    }

    @Transactional
    public RoadmapItem create(String area, String title, double hoursEstimated, Long topicId) {
        if (title == null || title.isBlank()) throw new IllegalArgumentException("title is required");
        if (hoursEstimated < 0 || !Double.isFinite(hoursEstimated)) throw new IllegalArgumentException("hoursEstimated must be >= 0");
        String a = (area == null || area.isBlank()) ? "BACKEND" : area.trim().toUpperCase();
        RoadmapItem r = new RoadmapItem();
        r.setArea(a);
        r.setTitle(title.trim());
        r.setHoursEstimated(hoursEstimated);
        if (topicId != null) r.setTopic(topicService.findById(topicId));
        return repository.save(r);
    }

    @Transactional
    public RoadmapItem updateProgress(Long id, Double hoursDone, Boolean completed) {
        RoadmapItem r = findById(id);
        if (hoursDone != null) {
            if (hoursDone < 0 || !Double.isFinite(hoursDone)) throw new IllegalArgumentException("hoursDone must be >= 0");
            r.setHoursDone(Math.min(hoursDone, r.getHoursEstimated() == 0 ? hoursDone : r.getHoursEstimated()));
        }
        if (completed != null) r.setCompleted(completed);
        if (r.isCompleted()) {
            r.setHoursDone(r.getHoursEstimated());
        }
        return repository.save(r);
    }

    @Transactional
    public void delete(Long id) {
        repository.deleteById(id);
    }

    @Transactional
    public void seedStudyRoadmap() {
        String[][] items = new String[][] {
            {"Fundamentos de computação, redes e internet", "40"},
            {"Linguagem de programação e estrutura de código", "60"},
            {"Bancos de dados e armazenamento", "40"},
            {"Construção de APIs e comunicação entre serviços", "40"},
            {"Autenticação, autorização e segurança", "30"},
            {"Testes automatizados", "30"},
            {"Arquitetura de software e sistemas distribuídos", "40"},
            {"DevOps, nuvem e observabilidade", "40"}
        };
        java.util.List<RoadmapItem> existingItems = repository.findAll();
        java.util.Set<String> existingTitles = (existingItems == null ? java.util.Set.of() : existingItems.stream()
                .map(RoadmapItem::getTitle).collect(java.util.stream.Collectors.toSet()));
        for (String[] it : items) {
            if (existingTitles.contains(it[0])) continue;
            java.util.List<org.example.entity.Topic> topics = topicService.findAll();
            org.example.entity.Topic topic = (topics == null ? java.util.List.<org.example.entity.Topic>of() : topics).stream()
                    .filter(t -> t.getName().equalsIgnoreCase(it[0]))
                    .findFirst().orElse(null);
            if (topic == null) {
                topic = topicService.create(it[0], it[0], "#64748b");
            }
            create("BACKEND", it[0], Double.parseDouble(it[1]), topic.getId());
            existingTitles.add(it[0]);
        }
    }

    public Map<String, Object> progress() {
        Map<String, Object> result = new LinkedHashMap<>();
        List<RoadmapItem> all = repository.findAll();
        java.util.Set<String> areas = new java.util.LinkedHashSet<>();
        for (RoadmapItem r : all) areas.add(r.getArea());
        if (areas.isEmpty()) areas.add("BACKEND");
        for (String area : areas) {
            List<RoadmapItem> items = all.stream().filter(r -> area.equals(r.getArea())).toList();
            double est = items.stream().mapToDouble(RoadmapItem::getHoursEstimated).sum();
            double done = items.stream().mapToDouble(RoadmapItem::getHoursDone).sum();
            long completed = items.stream().filter(RoadmapItem::isCompleted).count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("area", area);
            m.put("items", items.size());
            m.put("completedItems", completed);
            m.put("hoursEstimated", est);
            m.put("hoursDone", done);
            double percent = est == 0 ? 0.0 : (done * 100.0 / est);
            m.put("percent", Math.min(percent, 100.0));
            result.put(area, m);
        }
        return result;
    }
}
