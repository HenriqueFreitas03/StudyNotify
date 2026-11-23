package org.example.service;

import org.example.entity.Summary;
import org.example.entity.Topic;
import org.example.repository.SummaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SummaryService {

    private final SummaryRepository repository;
    private final TopicService topicService;

    public SummaryService(SummaryRepository repository, TopicService topicService) {
        this.repository = repository;
        this.topicService = topicService;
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
    public void delete(Long id) { repository.deleteById(id); }
}
