package org.example.service;

import org.example.entity.Roadmap;
import org.example.entity.RoadmapItem;
import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.example.repository.RoadmapItemRepository;
import org.example.repository.RoadmapNodeRepository;
import org.example.repository.RoadmapRepository;
import org.example.repository.SummaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class RoadmapSeedService {

    private static final String DEFAULT_ROADMAP_SLUG = "roadmap-geral";
    private static final String DEFAULT_ROADMAP_TITLE = "Roadmap Geral";

    private final RoadmapRepository roadmapRepository;
    private final RoadmapNodeRepository nodeRepository;
    private final SummaryRepository summaryRepository;
    private final RoadmapItemRepository roadmapItemRepository;
    private final TopicService topicService;

    public RoadmapSeedService(RoadmapRepository roadmapRepository,
                              RoadmapNodeRepository nodeRepository,
                              SummaryRepository summaryRepository,
                              RoadmapItemRepository roadmapItemRepository,
                              TopicService topicService) {
        this.roadmapRepository = roadmapRepository;
        this.nodeRepository = nodeRepository;
        this.summaryRepository = summaryRepository;
        this.roadmapItemRepository = roadmapItemRepository;
        this.topicService = topicService;
    }

    @jakarta.annotation.PostConstruct
    @Transactional
    public void seedOnStartup() {
        try {
            seedAll();
        } catch (Exception ignored) {
            // seeds nunca devem impedir a aplicacao de subir
        }
    }

    @Transactional
    public void seedAll() {
        migrateLegacyRoadmapItems();
        for (RoadmapDef def : definitions()) {
            Roadmap roadmap = upsertRoadmap(def);
            RoadmapNode previous = null;
            int order = 0;
            for (SectionDef sectionDef : def.sections()) {
                RoadmapNode section = upsertNode(roadmap, null, null, sectionDef.title(),
                        "Secao da trilha " + def.title(), RoadmapService.KIND_SECTION,
                        order++, 0, 0, null, null, null);
                for (TopicDef topic : sectionDef.topics()) {
                    Summary summary = resolveSummary(topic);
                    Topic linkedTopic = ensureTopic(topic);
                    RoadmapNode node = upsertNode(roadmap, section, previous, topic.title(),
                            topic.description(), RoadmapService.KIND_TOPIC, order++, 1, 4.0,
                            summary, linkedTopic, topic.docsUrl());
                    previous = node;
                }
            }
        }
    }

    /**
     * Migra RoadmapItem legado (flat, por horas) para nos TOPIC sob um roadmap default.
     * Idempotente: nao sobrescreve nos existentes e nao apaga dados legados.
     */
    void migrateLegacyRoadmapItems() {
        List<RoadmapItem> items = roadmapItemRepository.findAll();
        if (items == null || items.isEmpty()) return;

        Roadmap roadmap = upsertRoadmap(new RoadmapDef(DEFAULT_ROADMAP_SLUG, DEFAULT_ROADMAP_TITLE,
                "Migrado automaticamente dos dados legados de roadmap.", "GERAL", List.of()));

        Map<String, List<RoadmapItem>> byArea = new LinkedHashMap<>();
        for (RoadmapItem item : items) {
            String area = normalizeArea(item.getArea());
            byArea.computeIfAbsent(area, k -> new java.util.ArrayList<>()).add(item);
        }

        int order = (int) nodeRepository.countByRoadmap_Id(roadmap.getId());
        for (Map.Entry<String, List<RoadmapItem>> entry : byArea.entrySet()) {
            String area = entry.getKey();
            RoadmapNode section = upsertNode(roadmap, null, null, area,
                    "Itens migrados da area " + area, RoadmapService.KIND_SECTION,
                    order++, 0, 0, null, null, null);
            for (RoadmapItem item : entry.getValue()) {
                String title = item.getTitle() == null || item.getTitle().isBlank()
                        ? "Item legado " + item.getId()
                        : item.getTitle().trim();
                RoadmapNode existing = nodeRepository
                        .findByRoadmap_IdAndTitleIgnoreCase(roadmap.getId(), title)
                        .orElse(null);
                TopicDef legacyDef = new TopicDef(title,
                        "Conteudo migrado do roadmap legado (" + area + ").", null);
                if (existing != null) {
                    mergeLegacyStatus(existing, item);
                    if (existing.getSummary() == null) {
                        existing.setSummary(resolveSummary(legacyDef));
                    }
                    if (existing.getTopic() == null) {
                        existing.setTopic(ensureTopic(legacyDef));
                    }
                    nodeRepository.save(existing);
                    continue;
                }
                Summary summary = resolveSummary(legacyDef);
                RoadmapNode node = new RoadmapNode();
                node.setRoadmap(roadmap);
                node.setParent(section);
                node.setSummary(summary);
                node.setTopic(ensureTopic(legacyDef));
                node.setTitle(title);
                node.setDescription("Conteudo migrado do roadmap legado (" + area + ").");
                node.setKind(RoadmapService.KIND_TOPIC);
                node.setLevel(1);
                node.setOrderIndex(order++);
                node.setHoursEstimated(item.getHoursEstimated() > 0 ? item.getHoursEstimated() : 0);
                node.setStatus(legacyStatus(item));
                node.setCompletedAt(item.isCompleted() ? java.time.LocalDateTime.now() : null);
                nodeRepository.save(node);
            }
        }
    }

    private static String normalizeArea(String area) {
        if (area == null || area.isBlank()) return "GERAL";
        return area.trim().toUpperCase();
    }

    private static String legacyStatus(RoadmapItem item) {
        if (item.isCompleted()) return RoadmapService.STATUS_DONE;
        if (item.getHoursDone() > 0) return RoadmapService.STATUS_IN_PROGRESS;
        return RoadmapService.STATUS_TODO;
    }

    private static void mergeLegacyStatus(RoadmapNode node, RoadmapItem item) {
        if (RoadmapService.STATUS_DONE.equals(node.getStatus())) return;
        String legacy = legacyStatus(item);
        if (RoadmapService.STATUS_DONE.equals(legacy)) {
            node.setStatus(RoadmapService.STATUS_DONE);
            node.setCompletedAt(java.time.LocalDateTime.now());
        } else if (RoadmapService.STATUS_IN_PROGRESS.equals(legacy)
                && RoadmapService.STATUS_TODO.equals(node.getStatus())) {
            node.setStatus(RoadmapService.STATUS_IN_PROGRESS);
        }
        if (node.getSummary() == null) {
            // summary sera preenchido pelo caller quando necessario
        }
    }

    private Roadmap upsertRoadmap(RoadmapDef def) {
        Roadmap roadmap = roadmapRepository.findBySlugIgnoreCase(def.slug()).orElseGet(Roadmap::new);
        roadmap.setSlug(def.slug());
        roadmap.setTitle(def.title());
        roadmap.setDescription(def.description());
        roadmap.setArea(def.area());
        return roadmapRepository.save(roadmap);
    }

    private RoadmapNode upsertNode(Roadmap roadmap, RoadmapNode parent, RoadmapNode prerequisite,
                                   String title, String description, String kind, int order,
                                   int level, double hours, Summary summary, Topic topic, String docsUrl) {
        RoadmapNode node = nodeRepository
                .findByRoadmap_IdAndTitleIgnoreCase(roadmap.getId(), title)
                .orElseGet(RoadmapNode::new);
        node.setRoadmap(roadmap);
        node.setParent(parent);
        node.setPrerequisite(prerequisite);
        node.setSummary(summary);
        if (topic != null) node.setTopic(topic);
        node.setTitle(title);
        node.setDescription(description);
        node.setKind(kind);
        node.setLevel(level);
        node.setOrderIndex(order);
        node.setHoursEstimated(hours);
        node.setDocsUrl(docsUrl);
        if (node.getStatus() == null || node.getStatus().isBlank()) {
            node.setStatus(RoadmapService.STATUS_TODO);
        }
        return nodeRepository.save(node);
    }

    private Topic ensureTopic(TopicDef def) {
        String name = def.title() == null || def.title().isBlank() ? "Topico" : def.title().trim();
        String description = def.description() == null ? null : def.description();
        return topicService.ensureTopic(name, description, null);
    }

    private Summary resolveSummary(TopicDef topic) {
        Optional<Summary> existing = summaryRepository.findFirstByTitleIgnoreCase(topic.title());
        if (existing.isPresent()) return existing.get();
        Summary summary = new Summary();
        summary.setTitle(topic.title());
        summary.setContent(buildSummaryContent(topic));
        summary.setSourceUrl(topic.docsUrl());
        summary.setProcessingStatus("REVIEWED");
        return summaryRepository.save(summary);
    }

    private String buildSummaryContent(TopicDef topic) {
        String description = topic.description() == null ? "" : topic.description();
        String docs = topic.docsUrl() == null || topic.docsUrl().isBlank()
                ? "nao informada" : topic.docsUrl();
        return "## Visao geral\n\n" + description + "\n\n"
                + "## Conceitos-chave\n\n- O que e e por que importa.\n"
                + "- Termos e mecanismos principais.\n- Quando usar e quando evitar.\n\n"
                + "## Funcionamento interno\n\nAprofunde lendo a documentacao oficial e experimentando um exemplo pequeno.\n\n"
                + "## Exemplo pratico\n\n1. Reproduza o conceito em um projeto pequeno.\n"
                + "2. Altere parametros e observe o resultado.\n3. Registre o que aprendeu.\n\n"
                + "## Boas praticas\n\n- Comece simples e evolua.\n- Meca antes de otimizar.\n- Documente decisoes.\n\n"
                + "## Erros comuns / trade-offs\n\n- Ignorar requisitos e copiar solucoes.\n"
                + "- Otimizar cedo demais.\n- Nao testar cenarios de falha.\n\n"
                + "## Pontos-chave de revisao\n\n- Consigo explicar o conceito com minhas palavras.\n"
                + "- Sei implementar um exemplo minimo.\n- Conheco os principais trade-offs.\n\n"
                + "## Referencias\n\n- Documentacao oficial: " + docs + "\n";
    }

    // ---------- definicoes das 5 trilhas (baseadas no roadmap.sh) ----------

    private record TopicDef(String title, String description, String docsUrl) {}
    private record SectionDef(String title, List<TopicDef> topics) {}
    private record RoadmapDef(String slug, String title, String description, String area,
                              List<SectionDef> sections) {}

    private static TopicDef t(String title, String description, String docsUrl) {
        return new TopicDef(title, description, docsUrl);
    }

    private static SectionDef s(String title, TopicDef... topics) {
        return new SectionDef(title, List.of(topics));
    }

    private static RoadmapDef r(String slug, String title, String description, String area,
                                SectionDef... sections) {
        return new RoadmapDef(slug, title, description, area, List.of(sections));
    }

    private List<RoadmapDef> definitions() {
        return List.of(
                r("backend", "Backend", "Trilha de backend: fundamentos, dados, APIs, seguranca e entrega.", "BACKEND",
                        s("Fundamentos e linguagem",
                                t("HTTP, DNS e redes", "Como requisicoes web trafegam: DNS, TCP/IP, HTTP/HTTPS e TLS.", "https://developer.mozilla.org/en-US/docs/Web/HTTP"),
                                t("Git e fluxo de trabalho", "Versionamento, branches, merge/rebase e pull requests.", "https://git-scm.com/book/en/v2"),
                                t("Java moderno e orientacao a objetos", "Records, sealed classes, generics, collections, Optional e imutabilidade.", "https://dev.java/learn/")),
                        s("Dados e persistencia",
                                t("SQL e modelagem relacional", "Modelagem, chaves, indices, joins, transacoes e ACID.", "https://www.postgresql.org/docs/current/"),
                                t("Spring Data JPA e transacoes", "Entities, repositories, relacionamentos, N+1 e @Transactional.", "https://docs.spring.io/spring-data/jpa/reference/"),
                                t("Cache e NoSQL", "Redis para cache, MongoDB para documentos e criterios de escolha.", "https://redis.io/docs/latest/")),
                        s("APIs e seguranca",
                                t("REST, OpenAPI e validacao", "Design de recursos, status codes, paginacao, versionamento e OpenAPI.", "https://swagger.io/specification/"),
                                t("Autenticacao e autorizacao", "JWT, OAuth2, OIDC, RBAC e Spring Security.", "https://docs.spring.io/spring-security/reference/")),
                        s("Qualidade e entrega",
                                t("Testes automatizados", "Piramide de testes, JUnit 5, Mockito e Testcontainers.", "https://junit.org/junit5/docs/current/user-guide/"),
                                t("Docker e CI/CD", "Containers, imagens, GitHub Actions e deploy.", "https://docs.docker.com/get-started/"))),

                r("frontend", "Frontend", "Trilha de frontend: fundamentos web, React/TypeScript, qualidade e entrega.", "FRONTEND",
                        s("Fundamentos web",
                                t("HTML semantico e acessibilidade", "Estrutura semantica, formularios, ARIA e navegacao por teclado.", "https://developer.mozilla.org/en-US/docs/Web/HTML"),
                                t("CSS moderno e layout responsivo", "Flexbox, Grid, media queries e design responsivo.", "https://web.dev/learn/css"),
                                t("JavaScript moderno", "Modulos, promises, async/await e manipulacao do DOM.", "https://developer.mozilla.org/en-US/docs/Web/JavaScript")),
                        s("React e TypeScript",
                                t("React: componentes e hooks", "Componentes funcionais, estado, efeitos e composicao.", "https://react.dev/learn"),
                                t("TypeScript: tipos e generics", "Tipagem, interfaces, generics e narrowing seguro.", "https://www.typescriptlang.org/docs/handbook/intro.html"),
                                t("Estado e data fetching", "Estado local/global, cache de dados e invalidaÃ§Ã£o.", "https://tanstack.com/query/latest/docs/framework/react/overview")),
                        s("Qualidade e entrega",
                                t("Testes de frontend", "Testes de componentes e comportamento com Vitest/Testing Library.", "https://vitest.dev/guide/"),
                                t("Build, performance e deploy", "Bundle, code splitting, metricas e publicacao.", "https://vitejs.dev/guide/"))),

                r("fundamentos", "Fundamentos", "Trilha de fundamentos: sistemas operacionais, redes, algoritmos e Git.", "FUNDAMENTOS",
                        s("Computacao e sistemas operacionais",
                                t("Processos, threads e memoria", "Escalonamento, espaco de enderecos, heap/stack e I/O.", "https://docs.kernel.org/"),
                                t("Concorrencia e paralelismo", "Threads, locks, race conditions e modelos de concorrencia.", "https://docs.oracle.com/javase/tutorial/essential/concurrency/")),
                        s("Redes e internet",
                                t("TCP/IP, HTTP e TLS", "Camadas de rede, handshake, HTTPS e certificados.", "https://developer.mozilla.org/en-US/docs/Web/HTTP/Overview"),
                                t("DNS e roteamento", "Resolucao de nomes, TTL, balanceamento e proxies.", "https://www.cloudflare.com/learning/dns/what-is-dns/")),
                        s("Algoritmos e estruturas de dados",
                                t("Complexidade e Big-O", "Analise de tempo/espaaco e comparacao de algoritmos.", "https://www.bigocheatsheet.com/"),
                                t("Estruturas de dados essenciais", "Arrays, listas, hash maps, arvores, grafos e filas.", "https://visualgo.net/en"),
                                t("Git e colaboracao avancada", "Rebase, cherry-pick, conflitos e estrategias de branch.", "https://git-scm.com/docs"))),

                r("system-design", "System Design", "Trilha de system design: escalabilidade, dados, comunicacao e resiliencia.", "SYSTEM_DESIGN",
                        s("Escalabilidade e dados",
                                t("Escalabilidade horizontal e balanceamento", "Load balancers, statelessness e escala horizontal.", "https://github.com/donnemartin/system-design-primer"),
                                t("Replicacao, sharding e consistencia", "Modelos de replicacao, sharding e consistencia eventual.", "https://github.com/donnemartin/system-design-primer#sharding"),
                                t("CAP, PACELC e trade-offs", "Teoremas de consistencia e escolhas em sistemas distribuidos.", "https://github.com/donnemartin/system-design-primer#cap-theorem")),
                        s("Comunicacao e resiliencia",
                                t("Mensageria e event-driven", "Filas, topicos, Kafka/RabbitMQ e desacoplamento.", "https://kafka.apache.org/documentation/"),
                                t("Retry, timeout e circuit breaker", "Padroes de resiliencia para chamadas remotas.", "https://microservices.io/patterns/reliability/circuit-breaker.html"),
                                t("Idempotencia e exactly-once", "Reprocessamento seguro e garantias de entrega.", "https://microservices.io/patterns/communication-style/messaging.html")),
                        s("Arquitetura e operacao",
                                t("Monolitos, microsservicos e modularidade", "Criterios de decomposicao e custos operacionais.", "https://microservices.io/patterns/microservices.html"),
                                t("Cache, CDN e filas", "Estrategias de cache, invalidacao e distribuicao de conteudo.", "https://github.com/donnemartin/system-design-primer#cache"))),

                r("engenharia-software-ia", "Engenharia de Software com IA", "Trilha de IA aplicada: LLMs, RAG, avaliacao, arquitetura e seguranca.", "AI_ENGINEERING",
                        s("Fundamentos de IA aplicada",
                                t("LLMs, tokens e embeddings", "Como modelos de linguagem funcionam e representam texto.", "https://platform.openai.com/docs/concepts"),
                                t("Prompt engineering e grounding", "Instrucoes, contexto e fundamentacao em fontes.", "https://www.promptingguide.ai/")),
                        s("RAG e dados",
                                t("RAG: chunking e vector store", "Recuperacao de contexto, embeddings e bancos vetoriais.", "https://python.langchain.com/docs/concepts/rag/"),
                                t("Avaliacao e alucinacoes", "Metricas, testes e mitigacao de respostas incorretas.", "https://docs.ragas.io/en/stable/")),
                        s("Engenharia e etica",
                                t("Arquitetura de aplicacoes com LLM", "Orquestracao, ferramentas, custos e latencia.", "https://docs.anthropic.com/en/docs/overview"),
                                t("Seguranca, privacidade e custos", "Prompt injection, dados sensiveis e controle de gastos.", "https://owasp.org/www-project-top-10-for-large-language-model-applications/"),
                                t("Fine-tuning vs RAG vs prompts", "Quando ajustar o modelo, usar RAG ou apenas prompts.", "https://platform.openai.com/docs/guides/fine-tuning"))));
    }
}


