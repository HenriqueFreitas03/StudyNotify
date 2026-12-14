package org.example.service;

import org.example.entity.*;
import org.example.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;
import java.util.List;

@Service
public class TopicService {

    private static final Logger log = LoggerFactory.getLogger(TopicService.class);

    private final TopicRepository repository;
    private final SummaryRepository summaryRepository;
    private final RoadmapNodeRepository roadmapNodeRepository;
    private final QuestionRepository questionRepository;
    private final FlashcardRepository flashcardRepository;
    private final ExerciseRepository exerciseRepository;
    private final DocumentRepository documentRepository;
    private final StudyNoteRepository studyNoteRepository;
    private final StudySessionRepository studySessionRepository;
    private final FeedSourceRepository feedSourceRepository;
    private final FeedItemRepository feedItemRepository;
    private final RoadmapItemRepository roadmapItemRepository;
    private final QuestionDraftRepository questionDraftRepository;
    private final StudyPlanTaskRepository studyPlanTaskRepository;
    private final StudyRunRepository studyRunRepository;

    public TopicService(TopicRepository repository,
                        SummaryRepository summaryRepository,
                        RoadmapNodeRepository roadmapNodeRepository,
                        QuestionRepository questionRepository,
                        FlashcardRepository flashcardRepository,
                        ExerciseRepository exerciseRepository,
                        DocumentRepository documentRepository,
                        StudyNoteRepository studyNoteRepository,
                        StudySessionRepository studySessionRepository,
                        FeedSourceRepository feedSourceRepository,
                        FeedItemRepository feedItemRepository,
                        RoadmapItemRepository roadmapItemRepository,
                        QuestionDraftRepository questionDraftRepository,
                        StudyPlanTaskRepository studyPlanTaskRepository,
                        StudyRunRepository studyRunRepository) {
        this.repository = repository;
        this.summaryRepository = summaryRepository;
        this.roadmapNodeRepository = roadmapNodeRepository;
        this.questionRepository = questionRepository;
        this.flashcardRepository = flashcardRepository;
        this.exerciseRepository = exerciseRepository;
        this.documentRepository = documentRepository;
        this.studyNoteRepository = studyNoteRepository;
        this.studySessionRepository = studySessionRepository;
        this.feedSourceRepository = feedSourceRepository;
        this.feedItemRepository = feedItemRepository;
        this.roadmapItemRepository = roadmapItemRepository;
        this.questionDraftRepository = questionDraftRepository;
        this.studyPlanTaskRepository = studyPlanTaskRepository;
        this.studyRunRepository = studyRunRepository;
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
        Topic topic = repository.findById(id).orElse(null);
        if (topic == null) return;

        List<Summary> summaries = safe(summaryRepository.findByTopicId(id));
        for (Summary s : summaries) s.setTopic(null);
        if (!summaries.isEmpty()) summaryRepository.saveAll(summaries);

        List<RoadmapNode> nodes = safe(roadmapNodeRepository.findAll()).stream()
                .filter(n -> n.getTopic() != null && id.equals(n.getTopic().getId())).toList();
        for (RoadmapNode n : nodes) n.setTopic(null);
        if (!nodes.isEmpty()) roadmapNodeRepository.saveAll(nodes);

        List<Question> questions = safe(questionRepository.findByTopicId(id));
        for (Question q : questions) q.setTopic(null);
        if (!questions.isEmpty()) questionRepository.saveAll(questions);

        List<Flashcard> flashcards = safe(flashcardRepository.findAll()).stream()
                .filter(f -> f.getTopic() != null && id.equals(f.getTopic().getId())).toList();
        for (Flashcard f : flashcards) f.setTopic(null);
        if (!flashcards.isEmpty()) flashcardRepository.saveAll(flashcards);

        List<Exercise> exercises = safe(exerciseRepository.findByTopicId(id));
        for (Exercise e : exercises) e.setTopic(null);
        if (!exercises.isEmpty()) exerciseRepository.saveAll(exercises);

        List<Document> documents = safe(documentRepository.findByTopicId(id));
        for (Document d : documents) d.setTopic(null);
        if (!documents.isEmpty()) documentRepository.saveAll(documents);

        List<StudyNote> notes = safe(studyNoteRepository.findAll()).stream()
                .filter(n -> n.getTopic() != null && id.equals(n.getTopic().getId())).toList();
        for (StudyNote n : notes) n.setTopic(null);
        if (!notes.isEmpty()) studyNoteRepository.saveAll(notes);

        List<StudySession> sessions = safe(studySessionRepository.findAll()).stream()
                .filter(s -> s.getTopic() != null && id.equals(s.getTopic().getId())).toList();
        for (StudySession s : sessions) s.setTopic(null);
        if (!sessions.isEmpty()) studySessionRepository.saveAll(sessions);

        List<FeedSource> sources = safe(feedSourceRepository.findAll()).stream()
                .filter(s -> s.getTopic() != null && id.equals(s.getTopic().getId())).toList();
        for (FeedSource s : sources) s.setTopic(null);
        if (!sources.isEmpty()) feedSourceRepository.saveAll(sources);

        List<FeedItem> feedItems = safe(feedItemRepository.findByTopicId(id));
        for (FeedItem item : feedItems) item.setTopic(null);
        if (!feedItems.isEmpty()) feedItemRepository.saveAll(feedItems);

        List<RoadmapItem> roadmapItems = safe(roadmapItemRepository.findAll()).stream()
                .filter(r -> r.getTopic() != null && id.equals(r.getTopic().getId())).toList();
        for (RoadmapItem r : roadmapItems) r.setTopic(null);
        if (!roadmapItems.isEmpty()) roadmapItemRepository.saveAll(roadmapItems);

        List<QuestionDraft> drafts = safe(questionDraftRepository.findByTopicId(id));
        for (QuestionDraft d : drafts) d.setTopic(null);
        if (!drafts.isEmpty()) questionDraftRepository.saveAll(drafts);

        List<StudyPlanTask> planTasks = safe(studyPlanTaskRepository.findAll()).stream()
                .filter(t -> id.equals(t.getTopicId())).toList();
        for (StudyPlanTask t : planTasks) t.setTopicId(null);
        if (!planTasks.isEmpty()) studyPlanTaskRepository.saveAll(planTasks);

        List<StudyRun> runs = safe(studyRunRepository.findAll()).stream()
                .filter(r -> id.equals(r.getTopicId())).toList();
        for (StudyRun r : runs) r.setTopicId(null);
        if (!runs.isEmpty()) studyRunRepository.saveAll(runs);

        repository.delete(topic);
        log.info("Topico {} removido e referencias desvinculadas", id);
    }

    private static <T> List<T> safe(List<T> list) {
        return list == null ? List.of() : list;
    }

    public long count() {
        return repository.count();
    }
}
