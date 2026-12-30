package org.example.service;

import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.example.repository.RoadmapNodeRepository;
import org.example.repository.SummaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class SummaryService {

    private final SummaryRepository repository;
    private final TopicService topicService;
    private final RoadmapNodeRepository roadmapNodeRepository;

    public SummaryService(SummaryRepository repository, TopicService topicService,
                          RoadmapNodeRepository roadmapNodeRepository) {
        this.repository = repository;
        this.topicService = topicService;
        this.roadmapNodeRepository = roadmapNodeRepository;
    }

    @jakarta.annotation.PostConstruct
    @Transactional
    public void normalizeExistingStatuses() {
        for (Summary s : repository.findAll()) {
            if (s.getProcessingStatus() == null || s.getProcessingStatus().isBlank()) {
                s.setProcessingStatus("REVIEWED");
                repository.save(s);
            }
        }
    }

    @jakarta.annotation.PostConstruct
    @Transactional
    public void seed() {
        if (repository.count() == 0) {
            create("Java 17/21 para desenvolvedores", "Foque em records, sealed classes, pattern matching, text blocks e virtual threads (21).", findTopic("Java"));
            create("Spring Boot 3 essenciais", "Auto-configuracao, starters, profiles, actuator, validacao e tratamento de erros.", findTopic("Spring Boot"));
            create("Arquitetura limpa e hexagonal", "Separe dominio, aplicacao e infraestrutura. Dependencias apontam para o dominio.", findTopic("Arquitetura"));
            create("React + TypeScript", "Componentes funcionais, hooks, estado local vs global, fetch com cache, tipagem forte.", findTopic("Java"));
        }
    }

    private Long findTopic(String name) {
        return topicService.findAll().stream().filter(t -> t.getName().equalsIgnoreCase(name)).map(t -> t.getId()).findFirst().orElse(null);
    }

    public List<Summary> findAll() { return repository.findAll(); }

    public List<Summary> findAll(Long topicId) {
        if (topicId == null) return findAll();
        return repository.findByTopicId(topicId);
    }

    public Summary findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Summary not found: " + id));
    }

    /** Carrega resumo e topic em uma transacao propria, devolvendo entidade sem proxies lazy. */
    @Transactional(readOnly = true)
    public Summary findInitializedById(Long id) {
        if (id == null) return null;
        return repository.findWithTopicById(id).orElse(null);
    }

    /** Variante por titulo para nos cujo summary_id nao esta preenchido. */
    @Transactional(readOnly = true)
    public Summary findInitializedByTitle(String title) {
        if (title == null || title.isBlank()) return null;
        return repository.findFirstWithTopicByTitleIgnoreCase(title).orElse(null);
    }

    @Transactional
    public Summary create(String title, String content, Long topicId) {
        Summary s = new Summary();
        s.setTitle(title.trim());
        s.setContent(content);
        if (topicId != null) s.setTopic(topicService.findById(topicId));
        return repository.save(s);
    }

    @Transactional
    public Summary update(Long id, String title, String content, Long topicId, Boolean clearTopic) {
        Summary s = findById(id);
        if (title != null && !title.isBlank()) s.setTitle(title.trim());
        if (content != null) s.setContent(content);
        if (Boolean.TRUE.equals(clearTopic)) s.setTopic(null);
        else if (topicId != null) s.setTopic(topicService.findById(topicId));
        return repository.save(s);
    }

    @Transactional
    public Summary updateSourceUrl(Long id, String sourceUrl) {
        Summary s = findById(id);
        s.setSourceUrl(sourceUrl == null || sourceUrl.isBlank() ? null : sourceUrl.trim());
        return repository.save(s);
    }

    @Transactional
    public void delete(Long id) {
        Summary summary = findById(id);
        List<RoadmapNode> refs = roadmapNodeRepository.findBySummary_Id(id);
        for (RoadmapNode node : refs) {
            node.setSummary(null);
        }
        if (!refs.isEmpty()) {
            roadmapNodeRepository.saveAll(refs);
        }
        repository.delete(summary);
    }

    @Transactional
    public Summary upsertByUrl(String title, String content, Long topicId, String sourceUrl) {
        return upsertByUrl(title, content, topicId, sourceUrl, "REVIEWED");
    }

    @Transactional
    public Summary upsertByUrl(String title, String content, Long topicId, String sourceUrl, String status) {
        Summary s = null;
        String url = (sourceUrl == null) ? null : sourceUrl.trim();
        if (url != null && !url.isBlank()) {
            List<Summary> candidates = (topicId == null)
                    ? repository.findBySourceUrl(url)
                    : repository.findByTopicIdAndSourceUrl(topicId, url);
            if (candidates == null || candidates.isEmpty()) {
                candidates = repository.findBySourceUrl(url);
            }
            if (candidates != null && !candidates.isEmpty()) {
                s = candidates.get(0);
            }
        }
        if (s == null) {
            s = new Summary();
        }
        if (title != null && !title.isBlank()) s.setTitle(title.trim());
        if (content != null) s.setContent(content);
        if (topicId != null) {
            try { s.setTopic(topicService.findById(topicId)); } catch (Exception ignored) { }
        }
        if (url != null && !url.isBlank()) s.setSourceUrl(url);
        s.setProcessingStatus(normalizeStatus(status));
        return repository.save(s);
    }

    @Transactional
    public Summary updateStatus(Long id, String status) {
        Summary s = findById(id);
        s.setProcessingStatus(normalizeStatus(status));
        return repository.save(s);
    }

    public List<Summary> findByStatus(String status) {
        if (status == null || status.isBlank()) return findAll();
        return repository.findByProcessingStatusIgnoreCase(status.trim());
    }

    public boolean existsByTopicIdAndTitle(Long topicId, String title) {
        if (topicId == null || title == null || title.isBlank()) return false;
        return repository.existsByTopicIdAndTitleIgnoreCase(topicId, title.trim());
    }

    private static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) return "REVIEWED";
        String value = status.trim().toUpperCase();
        return switch (value) {
            case "INGESTED", "SUMMARIZED", "REVIEWED" -> value;
            default -> "REVIEWED";
        };
    }
}



