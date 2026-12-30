package org.example.service;

import org.example.entity.Summary;
import org.example.entity.Topic;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ComprehensiveContentSeedService {

    private final TopicService topicService;
    private final SummaryService summaryService;

    private static final Map<String, String> CONTENT = Map.ofEntries(
            Map.entry("Java", """
                    # Java - Guia Abrangente de Estudo

                    ## Visao geral
                    Java e uma linguagem orientada a objetos, fortemente tipada, compilada para bytecode executado na JVM. Prioriza portabilidade (write once, run anywhere), robustez e ecossistema maduro. Base para Spring Boot, Android e sistemas corporativos.

                    ## Fundamentos da linguagem
                    - Tipos primitivos (int, long, double, boolean, char) e wrappers (Integer, Long, etc.).
                    - Classes, objetos, construtores, metodos, campos; encapsulamento (private/public/protected).
                    - Heranca (extends) e polimorfismo; classes abstratas e interfaces.
                    - Sobrecarga (overload) e sobrescrita (override); anotacao @Override.
                    - Pacotes e imports; modificadores final, static, abstract.

                    ## Colecoes e Generics
                    - List (ArrayList, LinkedList), Set (HashSet, TreeSet), Map (HashMap, TreeMap).
                    - Generics para type safety: List<String>, Map<K,V>.
                    - Iteracao: for-each, Iterator, Streams.
                    - Complexidade: ArrayList acesso O(1), insercao O(n); HashMap O(1) medio.

                    ## Excecoes
                    - Hierarquia: Throwable -> Error/Exception -> RuntimeException (unchecked) e checked.
                    - try/catch/finally, try-with-resources para AutoCloseable.
                    - Criar excecoes customizadas estendendo Exception/RuntimeException.
                    - Evite engolir excecoes; log e relance quando necessario.

                    ## Programacao funcional (Java 8+)
                    - Lambdas e interfaces funcionais (Function, Consumer, Supplier, Predicate).
                    - Streams: filter, map, reduce, collect; operacoes intermediarias/terminais.
                    - Optional para evitar null; map/flatMap/orElse.
                    - Method references (::).

                    ## Concorrencia
                    - Thread, Runnable, ExecutorService, Future, CompletableFuture.
                    - Sincronizacao: synchronized, volatile, Lock, atomic (AtomicInteger).
                    - Virtual threads (Java 21): leves, ideais para I/O bloqueante; cuidado com pinning (synchronized).
                    - Concurrency utilities: CountDownLatch, Semaphore, BlockingQueue.

                    ## Recursos modernos (Java 17/21)
                    - Records: DTOs imutaveis com equals/hashCode/toString.
                    - Sealed classes: hierarquias controladas.
                    - Pattern matching (instanceof, switch).
                    - Text blocks (strings multilinha).
                    - Switch expressions e record patterns.

                    ## Memoria e GC
                    - Heap (young/old), stack por thread, metaspace.
                    - Garbage collectors: G1, ZGC, Shenandoah; tuning via flags.
                    - Evite leaks: referencias estaticas, listeners nao removidos.

                    ## Boas praticas
                    - Imutabilidade quando possivel; objetos de valor.
                    - Composicao sobre heranca.
                    - Injecao de dependencias; baixo acoplamento.
                    - Testes unitarios (JUnit 5, Mockito).
                    - Tratamento de erros explicito; logging estruturado.

                    ## Erros comuns
                    - NullPointerException: use Optional e validacoes.
                    - Concurrency bugs: data races; use estruturas thread-safe.
                    - Memory leaks por caches sem eviction.
                    - Overuse de heranca profunda.

                    ## Referencias
                    - Oracle Java Docs, Dev.java, JEPs.
                    """),
            Map.entry("Spring Boot", """
                    # Spring Boot - Guia Abrangente de Estudo

                    ## Visao geral
                    Spring Boot facilita criar aplicacoes Spring standalone com auto-configuracao, starters e server embutido (Tomcat). Foco em produtividade e convencoes.

                    ## Estrutura de projeto
                    - @SpringBootApplication combina @Configuration, @EnableAutoConfiguration, @ComponentScan.
                    - Pacotes: controller, service, repository, entity, dto, config.
                    - Configuracao: application.properties/yml, profiles (dev/prod).

                    ## Injecao de dependencias
                    - @Component, @Service, @Repository, @Controller/@RestController.
                    - Injecao por construtor (recomendado) vs @Autowired.
                    - @Bean em @Configuration para beans manuais.
                    - Escopos: singleton (default), prototype, request, session.

                    ## Web (Spring MVC)
                    - @RequestMapping, @GetMapping, @PostMapping, etc.
                    - @PathVariable, @RequestParam, @RequestBody, @ResponseBody.
                    - ResponseEntity para status/headers.
                    - Exception handlers globais: @RestControllerAdvice + @ExceptionHandler.
                    - Filtros e interceptors.

                    ## Validacao
                    - Bean Validation: @NotNull, @Size, @Email, @Valid em controller.
                    - Mensagens customizadas; groups.

                    ## Persistencia (Spring Data JPA)
                    - @Entity, @Id, @GeneratedValue, @Column.
                    - Repositorios: JpaRepository, query methods, @Query.
                    - @Transactional (readOnly para leituras).
                    - Fetch join para evitar N+1; entity graphs.
                    - Migrations: Flyway/Liquibase.

                    ## Seguranca (Spring Security)
                    - SecurityFilterChain, UserDetailsService, PasswordEncoder (bcrypt).
                    - Autorizacao por roles/authorities; method security @PreAuthorize.
                    - OAuth2/OIDC client e resource server.
                    - CSRF, CORS, headers de seguranca.

                    ## Observabilidade
                    - Actuator: health, metrics, info, env.
                    - Micrometer + Prometheus; tracing (OpenTelemetry).
                    - Logging estruturado (SLF4J/Logback).

                    ## Configuracao e profiles
                    - @Profile, spring.profiles.active.
                    - @ConfigurationProperties para config tipada.
                    - Externalizacao: env vars, config server.

                    ## Testes
                    - @SpringBootTest, @WebMvcTest, @DataJpaTest.
                    - MockMvc para controllers; Testcontainers para DB real.
                    - @MockBean para mocks no contexto.

                    ## Boas praticas
                    - Controllers finos; logica em services.
                    - DTOs para API; nao expor entidades.
                    - Transacoes curtas; readOnly em leituras.
                    - Tratamento de erros centralizado.
                    - Versionamento de API.

                    ## Erros comuns
                    - N+1 queries por lazy loading em loops.
                    - Transacoes longas causando locks.
                    - Expor entidades JPA diretamente.
                    - Falta de validacao de entrada.

                    ## Referencias
                    - Spring Boot Reference, Spring Framework, Spring Security, Spring Data JPA.
                    """),
            Map.entry("Estrutura de Dados", """
                    # Estruturas de Dados - Guia Abrangente

                    ## Visao geral
                    Estruturas de dados organizam informacao para operacoes eficientes. Escolha impacta complexidade de tempo/espaco e escalabilidade.

                    ## Arrays e Strings
                    - Acesso O(1); insercao/remocao O(n).
                    - Tecnicas: two pointers, sliding window, prefix sums.

                    ## Listas Ligadas
                    - Singly/doubly linked; insercao O(1) em extremos.
                    - Usos: LRU cache (com HashMap), filas.

                    ## Pilhas e Filas
                    - Stack LIFO; Queue FIFO; Deque (ambos).
                    - Aplicacoes: parsing, BFS, undo.

                    ## Hash Tables (HashMap)
                    - O(1) medio get/put; pior O(n) com colisoes.
                    - Colisao: chaining ou open addressing.
                    - Redimensionamento e fator de carga.

                    ## Arvores
                    - BST: O(log n) busca/insercao se balanceada.
                    - AVL/Red-Black: balanceamento automatico.
                    - Heap: fila de prioridade; heapsort.
                    - Trie: prefixos; autocomplete.

                    ## Grafos
                    - Representacao: matriz/lista de adjacencia.
                    - BFS (fila) para menor caminho (nao ponderado); DFS (pilha/recursao).
                    - Dijkstra (pesos nao negativos); Bellman-Ford; Floyd-Warshall.
                    - Topological sort; deteccao de ciclos.

                    ## Algoritmos de ordenacao
                    - O(n log n): merge sort, quick sort, heap sort.
                    - O(n^2): bubble, insertion, selection (pequenos).
                    - Counting/radix/bucket para casos especiais.

                    ## Busca
                    - Linear O(n); binaria O(log n) em array ordenado.

                    ## Complexidade (Big-O)
                    - Tempo vs espaco; pior/medio/melhor caso.
                    - Amortizado (ex.: ArrayList add).

                    ## Estruturas avancadas
                    - Union-Find (DSU); Segment tree; Fenwick tree (BIT).
                    - LRU cache: HashMap + doubly linked list.

                    ## Boas praticas
                    - Escolha estrutura pelo padrao de acesso.
                    - Meça antes de otimizar.
                    - Evite premature optimization.

                    ## Referencias
                    - CLRS, LeetCode, NeetCode, Exercism.
                    """),
            Map.entry("Arquitetura", """
                    # Arquitetura de Software - Guia Abrangente

                    ## Visao geral
                    Arquitetura define estrutura, componentes e suas interacoes para atender requisitos funcionais e nao funcionais (performance, escalabilidade, manutenibilidade).

                    ## Principios
                    - SOLID: SRP, OCP, LSP, ISP, DIP.
                    - Separacao de responsabilidades; alta coesao, baixo acoplamento.
                    - Inversao de dependencia: dependa de abstracoes.

                    ## Padroes arquiteturais
                    - Layered (camadas): apresentacao, aplicacao, dominio, infra.
                    - Hexagonal (Ports & Adapters): dominio isolado; adaptadores para I/O.
                    - Clean Architecture: dependencias apontam para o dominio.
                    - Microservicos: servicos autonomos, deploy independente.
                    - Event-driven: comunicacao por eventos.

                    ## Padroes de design
                    - Criacionais: Factory, Builder, Singleton, Prototype.
                    - Estruturais: Adapter, Decorator, Facade, Proxy.
                    - Comportamentais: Strategy, Observer, Command, State, Template Method.

                    ## DDD (Domain-Driven Design)
                    - Entidades, value objects, agregados, repositorios.
                    - Bounded contexts; ubiquitous language.
                    - Domain services e application services.

                    ## Microsservicos
                    - Database per service; API gateway; service discovery.
                    - Comunicacao sync (REST/gRPC) vs async (eventos).
                    - Saga para transacoes distribuidas; CQRS; event sourcing.
                    - Observabilidade: logs, metricas, tracing.

                    ## Resiliencia
                    - Retry com backoff; circuit breaker; timeout; bulkhead; fallback.
                    - Idempotencia em consumidores.

                    ## Documentacao
                    - ADR (Architecture Decision Records).
                    - Diagramas C4.

                    ## Boas praticas
                    - Decisoes registradas; evolucao incremental.
                    - Testabilidade e manutenibilidade como metricas.
                    - Evite over-engineering.

                    ## Referencias
                    - Refactoring Guru, Martin Fowler, Microservices.io, System Design Primer.
                    """),
            Map.entry("Fundamentos de computação, redes e internet", """
                    # Fundamentos de Computacao, Redes e Internet - Guia Abrangente

                    ## Computacao
                    - CPU, memoria (RAM, cache), armazenamento (SSD/HDD), I/O.
                    - Processos vs threads; scheduling; concorrencia vs paralelismo.
                    - Sistemas operacionais: gerenciamento de memoria, arquivos, processos.

                    ## Redes
                    - Modelo OSI/TCP-IP; camadas e protocolos.
                    - IP (v4/v6), sub-redes, CIDR, roteamento, BGP.
                    - TCP: 3-way handshake, controle de fluxo/congestao, confiabilidade.
                    - UDP: sem conexao, baixa latencia (DNS, streaming, jogos).
                    - DNS: resolucao recursiva/iterativa, registros (A, AAAA, CNAME, MX, TXT), TTL.
                    - DHCP, NAT, firewall, proxy.

                    ## Internet e Web
                    - HTTP/HTTPS: metodos, status codes, headers, cookies.
                    - TLS: handshake, certificados X.509, CA, cifragem simetrica/assimetrica.
                    - HTTP/2 (multiplexing) e HTTP/3 (QUIC).
                    - WebSockets para tempo real.

                    ## Terminal e Git
                    - Shell: ls, cd, grep, find, ps, top, curl, ssh.
                    - Git: init, clone, add, commit, branch, merge, rebase, push/pull, PR.
                    - Fluxo: feature branch, code review, merge.

                    ## Boas praticas
                    - Entenda camadas para diagnosticar (curl, dig, openssl).
                    - Logs e metricas de rede.
                    - Seguranca: TLS, firewall, least privilege.

                    ## Referencias
                    - MDN Web Docs, Cloudflare Learning, Pro Git, GitHub Docs.
                    """),
            Map.entry("Linguagem de programação e estrutura de código", """
                    # Linguagem de Programacao e Estrutura de Codigo - Guia Abrangente

                    ## Escolha da stack
                    - Dominar profundamente uma linguagem principal (Java/TypeScript).
                    - Entender runtime, GC, modelo de memoria, concorrencia.

                    ## Fundamentos
                    - Tipos, controle de fluxo, funcoes/metodos.
                    - OOP: encapsulamento, heranca, polimorfismo, abstracao.
                    - Funcional: funcoes puras, imutabilidade, higher-order functions.

                    ## Estruturas de codigo
                    - Modulos/pacotes; visibilidade; coesao.
                    - Naming claro; funcoes pequenas; early return.
                    - Tratamento de erros: excecoes vs Result types.

                    ## SOLID e Clean Code
                    - SRP, OCP, LSP, ISP, DIP.
                    - Nomes significativos; funcoes fazem uma coisa.
                    - DRY, KISS, YAGNI.
                    - Refatoracao continua.

                    ## Design Patterns
                    - Factory, Strategy, Observer, Builder, Adapter, Decorator, Singleton (cuidado).

                    ## Concorrencia
                    - Threads, locks, atomic, async/await, reactive.
                    - Evite estado compartilhado mutavel.

                    ## Testes
                    - Unitarios, integracao, property-based.
                    - TDD quando adequado.

                    ## Boas praticas
                    - Code review; linting; formatting.
                    - Documentacao de decisoes.
                    - Medir complexidade (cyclomatic).

                    ## Referencias
                    - Oracle Java Docs, MDN, Refactoring Guru.
                    """),
            Map.entry("Bancos de dados e armazenamento", """
                    # Bancos de Dados e Armazenamento - Guia Abrangente

                    ## Relacional (SQL)
                    - Modelagem: entidades, relacionamentos 1:N, N:N.
                    - Normalizacao (1NF-3NF); desnormalizacao consciente.
                    - Chaves primarias/estrangeiras; constraints.
                    - Indices B-tree/hash; regra de prefixo.
                    - Transacoes ACID; niveis de isolamento.
                    - SQL avancado: JOINs, agregacoes, window functions, CTEs.
                    - EXPLAIN ANALYZE para performance.

                    ## NoSQL
                    - Document (MongoDB): flexibilidade, embedding vs referencing.
                    - Key-value (Redis): cache, sessoes, rate limiting.
                    - Wide-column, graph, search (Elasticsearch).

                    ## Cache
                    - Redis com TTL e invalidacao explicita.
                    - Cache-aside, write-through, write-behind.
                    - Evitar stale data; consistencia eventual.

                    ## ORM (JPA/Hibernate)
                    - Entidades, relacionamentos, lazy/eager.
                    - N+1; fetch join; entity graphs.
                    - Migrations (Flyway/Liquibase).

                    ## Escalabilidade
                    - Replicacao (primary/replica), sharding.
                    - Connection pooling (HikariCP).
                    - Paginacao keyset vs offset.

                    ## Boas praticas
                    - Transacoes curtas; indices baseados em queries reais.
                    - Backup testado; monitoramento de slow queries.
                    - Least privilege por role.

                    ## Referencias
                    - PostgreSQL Docs, Use The Index Luke, Baeldung, MongoDB Manual, Redis Docs.
                    """),
            Map.entry("Construção de APIs e comunicação entre serviços", """
                    # Construcao de APIs e Comunicacao entre Servicos - Guia Abrangente

                    ## REST
                    - Recursos, verbos HTTP, status codes.
                    - Idempotencia (GET, PUT, DELETE).
                    - Versionamento; paginacao; filtros.
                    - DTOs e validacao.

                    ## GraphQL
                    - Schema tipado; queries flexiveis; resolve over/under-fetching.

                    ## gRPC
                    - Protobuf; binario; alta performance; streaming.

                    ## WebSockets
                    - Comunicacao bidirecional em tempo real.

                    ## OpenAPI/Swagger
                    - Contrato e documentacao interativa.

                    ## Webhooks
                    - Callbacks assincronos; verificacao de assinatura; retries.

                    ## Mensageria
                    - Kafka: log distribuido, particoes, consumer groups.
                    - RabbitMQ: exchanges/queues, routing.
                    - Idempotencia, DLQ, ordering, retry.

                    ## Integracao com LLMs
                    - Prompts, contexto, limites de tokens, custos.
                    - Validacao de saida; fallback.

                    ## Boas praticas
                    - Contratos versionados; backward compatibility.
                    - Rate limiting; timeouts; circuit breaker.
                    - Observabilidade de endpoints.

                    ## Referencias
                    - OpenAPI Spec, Kafka Docs, RabbitMQ Docs, Spring MVC.
                    """),
            Map.entry("Autenticação, autorização e segurança", """
                    # Autenticacao, Autorizacao e Seguranca - Guia Abrangente

                    ## Autenticacao
                    - Senhas: bcrypt/argon2 com salt.
                    - MFA; protecao contra brute force.
                    - JWT: header.payload.signature; claims; exp; validacao.

                    ## Autorizacao
                    - RBAC/ABAC; least privilege.
                    - OAuth2: flows (authorization code + PKCE), scopes.
                    - OIDC: camada de identidade (ID token).

                    ## Seguranca de aplicacao
                    - OWASP Top 10: injection, XSS, CSRF, SSRF, etc.
                    - Prepared statements; validacao de entrada.
                    - CSP; headers de seguranca; CORS restritivo.
                    - Secrets em vault/env; nunca em codigo.

                    ## Infraestrutura
                    - TLS em transito; criptografia em repouso quando necessario.
                    - Rate limiting; WAF; firewall.
                    - Logs de auditoria.

                    ## Boas praticas
                    - Defense in depth.
                    - Atualizacao de dependencias (CVEs).
                    - Testes de seguranca (SAST/DAST).

                    ## Referencias
                    - Spring Security, OWASP, JWT.io, OAuth 2.0 RFC.
                    """),
            Map.entry("Testes automatizados", """
                    # Testes Automatizados - Guia Abrangente

                    ## Piramide de testes
                    - Base: muitos unitarios (rapidos, isolados).
                    - Meio: integracao (componentes reais).
                    - Topo: E2E (fluxo completo).
                    - Carga/performance.

                    ## Unitarios
                    - JUnit 5: @Test, @BeforeEach, @ParameterizedTest.
                    - Mockito: @Mock, @InjectMocks, when/then, verify.
                    - Teste comportamento, nao implementacao.

                    ## Integracao
                    - @SpringBootTest, @DataJpaTest, @WebMvcTest.
                    - Testcontainers para DB/servicos reais.
                    - @MockBean para mocks no contexto.

                    ## E2E
                    - Playwright/Selenium; fluxos criticos.

                    ## Qualidade
                    - Cobertura e metrica, nao objetivo.
                    - Testes flaky: causas (timing, estado) e mitigacao.
                    - Determinismo; isolamento de testes.

                    ## TDD/BDD
                    - Red-Green-Refactor.
                    - Cenarios em linguagem de negocio (Cucumber).

                    ## Boas praticas
                    - Testes rapidos e independentes.
                    - Dados de teste isolados.
                    - CI executa testes em cada PR.

                    ## Referencias
                    - JUnit 5, Mockito, Testcontainers, Martin Fowler.
                    """),
            Map.entry("Arquitetura de software e sistemas distribuídos", """
                    # Arquitetura e Sistemas Distribuidos - Guia Abrangente

                    ## Fundamentos
                    - CAP theorem; consistencia eventual.
                    - Latencia, throughput, disponibilidade.

                    ## Padroes distribuidos
                    - API Gateway, service discovery.
                    - Circuit breaker, retry, timeout, bulkhead, fallback.
                    - Saga, CQRS, event sourcing.
                    - Database per service.

                    ## Mensageria
                    - Kafka, RabbitMQ; idempotencia, DLQ, ordering.

                    ## Observabilidade
                    - Logs, metricas, tracing (OpenTelemetry).
                    - Health checks (liveness/readiness).

                    ## Deploy
                    - Containers (Docker), orquestracao (Kubernetes).
                    - CI/CD; infra as code.

                    ## Boas praticas
                    - Contratos versionados; backward compat.
                    - Autonomia de servicos; ownership.
                    - Evitar chatty calls; batching.

                    ## Referencias
                    - Microservices.io, System Design Primer, Martin Fowler.
                    """),
            Map.entry("DevOps, nuvem e observabilidade", """
                    # DevOps, Nuvem e Observabilidade - Guia Abrangente

                    ## Containers
                    - Docker: Dockerfile, image, container, registry, volumes, networks.
                    - Multi-stage build; imagens pequenas.

                    ## Orquestracao
                    - Kubernetes: pods, services, deployments, configmaps, secrets.
                    - Liveness/readiness probes; HPA.

                    ## CI/CD
                    - GitHub Actions: workflows YAML, jobs, steps, runners, secrets.
                    - Build, test, deploy automatizado.

                    ## Cloud
                    - IaaS/PaaS/SaaS; escalabilidade horizontal/vertical.
                    - Infra as Code (Terraform).

                    ## Observabilidade
                    - Logs estruturados; metricas (Prometheus); tracing (OpenTelemetry).
                    - Dashboards (Grafana); alertas.

                    ## Boas praticas
                    - Imutabilidade de infra.
                    - Monitorar SLIs/SLOs/SLAs.
                    - Automacao de tudo; rollback rapido.

                    ## Referencias
                    - Docker Docs, Kubernetes Docs, GitHub Actions, OpenTelemetry.
                    """)
    );

    private final CuratedContentSeedService curatedContentSeedService;

    public ComprehensiveContentSeedService(TopicService topicService, SummaryService summaryService,
                                           CuratedContentSeedService curatedContentSeedService) {
        this.topicService = topicService;
        this.summaryService = summaryService;
        this.curatedContentSeedService = curatedContentSeedService;
    }

    @jakarta.annotation.PostConstruct
    @Transactional
    public void seedOnStartup() {
        try { seedAll(); } catch (Exception ignored) { }
    }

    @Transactional
    public void seedAll() {
        List<Topic> topics = topicService.findAll();
        if (topics == null) return;
        for (Topic t : topics) {
            seedTopic(t);
        }
    }

    @Transactional
    public void seedTopic(Topic t) {
        if (t == null || t.getName() == null) return;
        // Etapa M1: somente os 12 topicos macro recebem seed.
        if (!MacroTopics.isMacroName(t.getName())) return;
        String content = CONTENT.get(t.getName().trim());
        if (content != null && !content.isBlank()) {
            String title = "Conteudo Abrangente - " + t.getName().trim();
            List<Summary> existing = summaryService.findAll(t.getId());
            if (existing == null || existing.stream().noneMatch(s -> title.equalsIgnoreCase(s.getTitle()))) {
                summaryService.create(title, content.trim(), t.getId());
            }
        }
        curatedContentSeedService.seedTopic(t);
    }
}
