package org.example.service;

import org.example.entity.Topic;
import org.example.repository.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;
import java.util.List;

@Service
public class TopicService {

    private final TopicRepository repository;

    public TopicService(TopicRepository repository) {
        this.repository = repository;
    }

    @PostConstruct
    @Transactional
    public void seed() {
        if (repository.count() == 0) {
            createSeed("Java", "Linguagem Java e recursos modernos (records, sealed, virtual threads).", "#f59e0b");
            createSeed("Spring Boot", "Framework Spring Boot: auto-config, starters, JPA, REST, segurança.", "#22c55e");
            createSeed("Estrutura de Dados", "Estruturas de dados e algoritmos fundamentais.", "#3b82f6");
            createSeed("Arquitetura", "Arquitetura de software: clean, hexagonal, padrões.", "#8b5cf6");
        }
    }

    private void createSeed(String name, String description, String color) {
        Topic t = new Topic();
        t.setName(name);
        t.setDescription(description);
        t.setColor(color);
        repository.save(t);
    }

    public List<Topic> findAll() {
        return repository.findAll();
    }

    public Topic findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Topic not found: " + id));
    }

    @Transactional
    public Topic create(String name, String description, String color) {
        Topic t = new Topic();
        t.setName(name.trim());
        t.setDescription(description);
        t.setColor(color);
        return repository.save(t);
    }

    @Transactional
    public Topic update(Long id, String name, String description, String color) {
        Topic t = findById(id);
        if (name != null && !name.isBlank()) t.setName(name.trim());
        if (description != null) t.setDescription(description);
        if (color != null) t.setColor(color);
        return repository.save(t);
    }

    @Transactional
    public void delete(Long id) {
        repository.deleteById(id);
    }

    public long count() {
        return repository.count();
    }
}
