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
        // base topics
        ensureTopic("Java", "Linguagem Java e recursos modernos (records, sealed, virtual threads).", "#f59e0b");
        ensureTopic("Spring Boot", "Framework Spring Boot: auto-config, starters, JPA, REST, segurança.", "#22c55e");
        ensureTopic("Estrutura de Dados", "Estruturas de dados e algoritmos fundamentais.", "#3b82f6");
        ensureTopic("Arquitetura", "Arquitetura de software: clean, hexagonal, padrões.", "#8b5cf6");

        // study roadmap topics
        ensureTopic("Fundamentos de computação, redes e internet", "DNS, HTTP/HTTPS, TCP/IP, TLS/SSL, proxy reverso, sistemas operacionais, terminal, Git.", "#0ea5e9");
        ensureTopic("Linguagem de programação e estrutura de código", "Stack principal, estruturas de dados, algoritmos, OOP, funcional, concorrência, SOLID, Clean Code, Design Patterns.", "#22c55e");
        ensureTopic("Bancos de dados e armazenamento", "SQL, modelagem, índices, transações, ACID, NoSQL, cache, busca.", "#f97316");
        ensureTopic("Construção de APIs e comunicação entre serviços", "REST, GraphQL, gRPC, WebSockets, OpenAPI, webhooks, filas, integração com IA/LLMs.", "#8b5cf6");
        ensureTopic("Autenticação, autorização e segurança", "JWT, OAuth2, OIDC, RBAC/ABAC, OWASP Top 10, hashing seguro, CORS, rate limiting.", "#ef4444");
        ensureTopic("Testes automatizados", "Pirâmide de testes, unitários, integração, E2E, carga, mocks, TDD/BDD.", "#14b8a6");
        ensureTopic("Arquitetura de software e sistemas distribuídos", "Clean Architecture, Hexagonal, DDD, microsserviços, mensageria, resiliência, CAP.", "#6366f1");
        ensureTopic("DevOps, nuvem e observabilidade", "Docker, Kubernetes, CI/CD, cloud, logs, métricas, tracing, health checks.", "#64748b");
    }

    private void createSeed(String name, String description, String color) {
        ensureTopic(name, description, color);
    }

    @Transactional
    public Topic ensureTopic(String name, String description, String color) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("name is required");
        String trimmed = name.trim();
        java.util.List<Topic> all = repository.findAll();
        Topic existing = (all == null ? java.util.List.<Topic>of() : all).stream()
                .filter(t -> t.getName() != null && t.getName().equalsIgnoreCase(trimmed))
                .findFirst().orElse(null);
        if (existing != null) return existing;
        Topic t = new Topic();
        t.setName(trimmed);
        t.setDescription(description);
        t.setColor(color);
        return repository.save(t);
    }

    public List<Topic> findAll() {
        List<Topic> all = repository.findAll();
        return all == null ? java.util.List.of() : all;
    }

    public Topic findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Topic not found: " + id));
    }

    @Transactional
    public Topic create(String name, String description, String color) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("name is required");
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
