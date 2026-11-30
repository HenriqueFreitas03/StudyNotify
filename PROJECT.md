# StudyNotify - Plataforma de Estudos e Notificações

## Project Overview
Spring Boot 3.2.5 application that started as an email notification system and is evolving into a **local study platform** for the student profile **Henrique**. In general, it is a **study content repository**: contents (questions and readings) are collected via scraping/queries, stored in the database, and organized in the best way for studying (by topic, difficulty, and study method).

It combines a study checklist, periodic web notifications (SSE), optional email reminders, and (planned) modules for topics, question practice, content ingestion/summaries, and study techniques (Pomodoro, Feynman, session planner).

Single-user mode (no authentication): the profile "Henrique" is the default/only user.

## Current Stack
- **Java**: 17
- **Spring Boot**: 3.2.5
- **Mail**: spring-boot-starter-mail (JavaMailSender)
- **Templates**: spring-boot-starter-thymeleaf
- **Web**: spring-boot-starter-web + validation
- **Persistence**: spring-boot-starter-data-jpa + H2 (in-memory by default; file-based optional for local persistence)
- **Resilience**: spring-retry + spring-boot-starter-aop
- **Async**: @EnableAsync / @Async
- **Build**: Maven
- **Test**: JUnit 5 + Mockito + Awaitility
- **Frontend**: Separate React + Vite + TypeScript app under `frontend/` (SSE client); Thymeleaf retained only for email templates

## Project Structure
```
StudyNotify/
├── pom.xml
├── PROJECT.md
├── src/
│   ├── main/
│   │   ├── java/org/example/
│   │   │   ├── App.java                  # Entry point (@EnableAsync, @EnableRetry, @EnableScheduling)
│   │   │   ├── config/
│   │   │   │   ├── EmailProperties.java  # Multi-SMTP provider config
│   │   │   │   ├── MailConfig.java       # Builds named JavaMailSender beans
│   │   │   │   └── MailSenderRegistry.java
│   │   │   ├── controller/
│   │   │   │   ├── ChecklistController.java        # /api/checklist/*
│   │   │   │   ├── EmailConfigController.java      # /api/email-config/*
│   │   │   │   ├── EmailController.java            # /api/emails/*
│   │   │   │   ├── EmailQueueController.java       # /api/emails/queue/*
│   │   │   │   ├── NotificationConfigController.java # /api/notification-config/*
│   │   │   │   ├── NotificationController.java     # /api/notifications/*
│   │   │   │   └── WebController.java
│   │   │   ├── dto/EmailRequest.java
│   │   │   ├── entity/
│   │   │   │   ├── ChecklistItem.java
│   │   │   │   ├── EmailQueue.java
│   │   │   │   └── EmailStatus.java
│   │   │   ├── repository/
│   │   │   │   ├── ChecklistItemRepository.java
│   │   │   │   └── EmailQueueRepository.java
│   │   │   ├── scheduler/EmailQueueScheduler.java
│   │   │   └── service/
│   │   │       ├── AsyncEmailService.java     # @Async facade
│   │   │       ├── ChecklistService.java
│   │   │       ├── EmailQueueService.java     # Queue + persistence
│   │   │       ├── EmailService.java          # Sync sending + retry + templates
│   │   │       └── NotificationService.java
│   │   └── resources/
│   │       ├── application.properties
│   │       └── templates/
│   │           ├── index.html
│   │           └── email/welcome.html
│   └── test/
│       └── java/org/example/...
├── frontend/                    # React + Vite + TS (separate app)
│   ├── package.json
│   ├── index.html
│   └── src/
└── target/...
```

## Configuration (application.properties)
```properties
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${MAIL_USERNAME:seu-email@gmail.com}
spring.mail.password=${MAIL_PASSWORD:sua-senha-de-app}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.mail.properties.mail.smtp.starttls.required=true

# H2 (in-memory by default)
spring.datasource.url=jdbc:h2:mem:studynotify;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
spring.jpa.hibernate.ddl-auto=update
spring.h2.console.enabled=true

# StudyNotify web notifications
studynotify.notification.interval-ms=30000
studynotify.notification.title=Hora de estudar!
studynotify.notification.message=Você tem uma notificação de estudo pendente. Marque a tarefa gatilho da checklist para desativá-la.

# Email notifications (single user mode)
studynotify.email.enabled=false
studynotify.email.to=seu-email@gmail.com
```

> For local persistence across restarts, switch H2 to file mode: `jdbc:h2:file:./data/studynotify`.

## EmailService API
```java
@Service
public class EmailService {
    public void sendEmail(String to, String subject, String text)
    public void sendEmail(String provider, String to, String subject, String text)
    public void sendHtmlEmail(String to, String subject, String htmlContent)
    public void sendHtmlEmail(String provider, String to, String subject, String htmlContent)
    public void sendTemplatedEmail(String to, String subject, String templateName, Map<String,Object> variables)
    public void sendTemplatedEmail(String provider, String to, String subject, String templateName, Map<String,Object> variables)
}
```
All send methods are annotated `@Retryable(maxAttempts = 3, backoff = @Backoff(delay = 1000))` with `@Recover` fallbacks.
`AsyncEmailService` exposes the same methods annotated `@Async`.

## REST API (existing)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/emails/text` | Send plain text email (async) |
| POST | `/api/emails/html` | Send HTML email (async) |
| POST | `/api/emails/template` | Send templated email (async) |
| POST | `/api/emails/queue/text?provider=&scheduledAt=` | Enqueue text email |
| POST | `/api/emails/queue/html?provider=&scheduledAt=` | Enqueue HTML email |
| POST | `/api/emails/queue/template?provider=&scheduledAt=` | Enqueue templated email |
| GET  | `/api/checklist` | List checklist items |
| POST | `/api/checklist` | Create checklist item |
| PUT  | `/api/checklist/{id}/toggle` | Toggle checklist item (trigger dismisses notification) |
| DELETE | `/api/checklist/{id}` | Delete checklist item |
| GET  | `/api/notifications/stream` | SSE stream (notification / dismiss) |
| POST | `/api/notifications/dismiss` | Dismiss active notification |
| GET  | `/api/email-config` | Get email notification config |
| POST | `/api/email-config/toggle` | Toggle email notifications |
| GET  | `/api/notification-config` | Get web notification config |
| POST | `/api/notification-config/toggle` | Toggle web notifications |
| POST | `/api/notification-config/time` | Set notification time |

Queued emails are persisted in H2 and processed every 5s by `EmailQueueScheduler`.
`EmailQueue` status flow: `PENDING` → `SENT` / `FAILED`.

## Setup Instructions
1. **Gmail App Password required** (not regular password):
   - Enable 2FA on Google Account
   - Generate App Password: Security → App Passwords
2. **Set environment variables**:
   ```bash
   export MAIL_USERNAME=seu-email@gmail.com
   export MAIL_PASSWORD=sua-app-password
   ```
3. **Run**:
   ```bash
   mvn spring-boot:run
   ```
   Access `http://localhost:8080`.

## Commands
| Command | Description |
|---------|-------------|
| `mvn compile` | Compile project |
| `mvn test` | Run tests |
| `mvn spring-boot:run` | Run application |
| `mvn clean package` | Build JAR |

## Test Results
- ✅ AppTest - Context loads successfully
- ✅ EmailServiceTest - Email sending mocked and verified (Awaitility for async)
- ✅ EmailControllerTest - 5 integration tests (text, html, template, validation)
- ✅ EmailQueueControllerTest - 6 integration tests (text, html, template, with provider/scheduledAt, validation)

## Implemented (current)
- [x] HTML email support (MimeMessageHelper)
- [x] Email templates (Thymeleaf)
- [x] Async email sending (@Async)
- [x] Retry mechanism for failed sends (Spring Retry)
- [x] REST endpoint for sending emails
- [x] Email queue/persistence (JPA + H2)
- [x] Configuration for multiple SMTP providers
- [x] Email scheduling (scheduler + `scheduledAt`)
- [x] Checklist de estudo com itens gatilho
- [x] Notificações web via SSE + notificação por e-mail opcional
- [x] Configuração de horário de notificação
- [x] Gerenciador de topicos/materias (CRUD /api/topics + seed + dashboard)
- [x] Ingestao RSS/feeds (FeedSource, FeedItem, /api/feeds/*; dedup por link; cria summaries por topico)
- [x] Auto-criacao de topico (QuestionDraft, TopicBootstrapService, /api/topics/{id}/bootstrap, /api/question-drafts, approve/reject)
- [x] Roadmap por horas (RoadmapItem, /api/roadmap/*, progresso por area BACKEND/FRONTEND)
- [x] Ingestao de sites/GitHub (RSS ou scraping) via /api/ingestion/site e seed de fontes importantes
- [x] Fase 4: StudyMethod runner (StudyMethod, StudyMethodStep, StudyRun) + endpoints /api/study-methods e /api/study-runs
- [x] Fase 5: LLM restrito a duvidas especificas (POST /api/llm/ask com contexto local)
- [x] Roadmap de estudos com topicos (8 areas) + seed /api/roadmap/seed-study e fontes RSS /api/feeds/seed-study
- [x] Conteudo de estudo expandido com referencias a documentacao oficial (MDN, Cloudflare, Oracle, Dev.java, PostgreSQL, MongoDB, Redis, OpenAPI, Kafka/RabbitMQ, Spring Security, JWT/OAuth2, OWASP, JUnit/Mockito/Testcontainers, Docker, GitHub Actions, Refactoring Guru, Microservices.io)
- [x] Métricas de cobertura de conteúdo por tópico + endpoint /api/content/gaps (Etapa 1)
- [x] Modelo híbrido: difficulty/tags em Question e Flashcard + entidade Exercise com CRUD /api/exercises (Etapa 2)
- [x] Seed curado com questões por dificuldade, flashcards por subtópico e exercícios (Etapa 3)
- [x] Transformação da ingestão em resumos referenciados e flashcards, com status ingested/summarized/reviewed (Etapa 4)
- [x] Frontend React servido pelo backend em `/` quando `frontend/dist` existe (corrige 404 ao abrir o sistema)

## Conteudo de estudo adicionado (bases oficiais)

Conteudos (resumos, flashcards e questoes) foram expandidos com referencias a documentacao oficial, organizados por topico:

- Fundamentos: HTTP/Web (MDN), DNS/Redes (Cloudflare), Git (Pro Git), GitHub (PRs/review).
- Java e build: Java Core/POO (Oracle), Concorrencia/Virtual Threads (Dev.java), Maven/Gradle.
- Banco de dados: PostgreSQL, Spring Data JPA/Hibernate, MongoDB, Redis.
- APIs: Spring Boot/MVC, OpenAPI/Swagger, Kafka/RabbitMQ.
- Seguranca: Spring Security, JWT/OAuth2, OWASP Top Ten.
- Testes: JUnit 5, Mockito, Testcontainers.
- DevOps: Docker, GitHub Actions.
- Arquitetura: SOLID/Padroes (Refactoring Guru), Microsservicos (Microservices.io).

Fontes RSS de estudo (seedStudySources): Baeldung, Dev.to (java), InfoQ, alem das fontes importantes (Oracle/Spring/GitHub).

## Adaptations (roadmap → projeto atual)
The original roadmap assumed a frontend-only app with `localStorage`. This project instead uses a **Spring Boot backend with JPA/H2**, a **Thymeleaf + vanilla JS frontend**, and **single-user mode (Henrique)**. Therefore:
- "Persistência local" is provided by **H2 + JPA entities/repositories** (optionally file-based H2) instead of `localStorage`/JSON.
- "Dashboard do estudante" is served by the separate frontend app (`frontend/`) consuming REST endpoints (CORS enabled), not Thymeleaf.
- "Perfil (Henrique)" is a single-user profile (no auth); stored as a `Profile`/`Student` entity or application config.
- New modules (topics, questions, documents, summaries, pomodoro) will be added as **JPA entities + services + REST controllers + UI sections**, reusing the existing notification/email infrastructure (study reminders).
- File uploads and web scraping require new dependencies (e.g. Apache PDFBox, Jsoup) and local storage under `./data`.

---

## Roadmap de Estudos (Etapas)

### Etapa 1: Estrutura Base Local & Perfil
Objetivo: criar a estrutura inicial da plataforma de estudos e centralizar os dados locais.

- [ ] **Configuração do Ambiente / Persistência**: consolidar persistência local via JPA + H2 (file-based opcional); criar migrações/seed inicial.
- [ ] **Perfil do Estudante (Henrique)**: entidade `Profile`/`Student` (nome, e-mail, avatar opcional) e exibição no dashboard; single-user.
- [x] **Dashboard do Estudante**: visão geral de progresso básico (tópicos cadastrados, questões respondidas, taxa de acerto, tempo estudado) na página principal (`/api/dashboard`).
- [x] **Gerenciador de Tópicos/Matérias**: CRUD de disciplinas (`Topic`: id, nome, descrição, cor, createdAt) com endpoints `/api/topics`; seed inicial: Java, Spring Boot, Estrutura de Dados, Arquitetura.

### Etapa 2: Módulo de Resolução de Questões
Objetivo: permitir o treino de questões técnicas e de concursos/certificações.

- [x] **Banco de Questões Local**: entidade `Question` (pergunta, alternativas A–D, resposta correta, explicação/gabarito comentado, categoria, tópico) + `QuestionAttempt` (escolha, correto/errado, data).
- [x] **Interface de Resolução**: exibição dinâmica de perguntas, seleção de alternativas, feedback imediato (certo/errado) com gabarito comentado.
- [x] **Métricas e Histórico**: registro de erros/acertos por matéria, taxa de precisão (%) e filtro para re-resolver questões erradas (`/api/questions/wrong`).
- [x] **Endpoints**: `/api/questions` (CRUD), `/api/questions/quiz`, `/api/questions/{id}/answer`, `/api/metrics`.

### Etapa 3: Módulo de Conteúdo e Extração de Resumos
Objetivo: ingerir documentos e artigos para estudo sintetizado.

- [x] **Processamento de Documentos Locais**: upload/leitura de `.pdf`, `.md`, `.txt` (multipart `/api/documents/upload`); armazenamento em `./data/uploads`; extração de texto (PDFBox para PDF).
- [x] **Web Scraping / Extrator de Artigos**: entrada de URLs (blogs técnicos, docs oficiais Java/Spring); extração de texto limpo (Jsoup, removendo anúncios/menus/scripts).
- [x] **Resumos & Flashcards**: entidades `Summary`, `Highlight`, `Flashcard` vinculadas a tópicos; leitor de resumos com highlighter e notas.
- [x] **Endpoints**: `/api/documents`, `/api/documents/{id}/text`, `/api/articles/extract`, `/api/summaries`, `/api/flashcards`.

### Etapa 4: Métodos de Estudo e Cronômetros
Objetivo: aumentar a produtividade com técnicas comprovadas de foco.

- [x] **Cronômetro Pomodoro Customizável**: tempos configuráveis (ex.: 25 min foco / 5 min descanso), alertas sonoros/visuais de transição; registro de sessões.
- [x] **Técnica Feynman / Bloco de Anotações**: área dedicada para explicar conceitos com próprias palavras ao final de cada sessão (`Note`/Feynman).
- [x] **Planejador de Sessões**: registro do tempo total estudado por matéria/dia (`StudySession`: tópico, início, fim, duração, tipo foco/pausa, notas) e agregações.

### Integrações com infraestrutura existente
- [ ] Reaproveitar notificações SSE/e-mail para lembretes de estudo por tópico/horário.
- [ ] Vincular questões/resumos aos itens da checklist de estudo existente.

---

## Possível Melhoria Futura (não prioritária)
- **Geração de Conteúdo com LLM Local**: usar um modelo local (ex.: Ollama/LM Studio) como copiloto de autoria para gerar rascunhos de questões (com alternativas, gabarito comentado e dificuldade) e sugerir trilhas/roadmaps de estudo por tópico. Fluxo proposto: geração de `QuestionDraft` → revisão/aprovação → virar `Question` oficial; roadmap assistido por métricas de desempenho. Requer validação humana, deduplicação e grounding no corpus local (resumos/docs) para evitar alucinações. Considerar apenas após as Etapas 1–4 estarem estáveis.

## Next Steps (Engineering)
- [x] Ops/metrics (actuator health + info)
  - [ ] Production database (PostgreSQL instead of H2)
- [ ] Security on the REST API (API key / OAuth2)
- [ ] More templates (welcome, reminder, digest)
- [ ] Testes para novos módulos (topics, questions, documents, study sessions)

## Notes
- A notificação inicial pode aparecer logo na inicialização (o scheduler roda com delay 0).
- Para desativar o envio automático de e-mail, basta `studynotify.email.enabled=false`.
- A senha do remetente é uma **App Password**, nunca a senha normal do Gmail. Se vazar, revogue-a no painel do Google e gere outra.
- Persistência: H2 in-memory por padrão; para dados locais persistentes, use `jdbc:h2:file:./data/studynotify`.

---

## Plano de Evolucao (proposto)

### Fase 1 - Ingestao RSS + conteudo por topico
- Entidades: FeedSource, FeedItem; repos, RssIngestionService (Jsoup XML), FeedController.
- Cria FeedItems e Summaries por topico; dedup por link; fetch manual.
- UI: secao Feeds.

### Fase 2 - Auto-criacao de topico (busca + cria questoes/textos)
- Entidade QuestionDraft; TopicBootstrapService; aprovacao manual promove para Question.
- Endpoints: POST /api/topics/{id}/bootstrap, /api/question-drafts, approve.

### Fase 3 - Roadmap por horas (backend/frontend)
- Entidades Roadmap, RoadmapItem; RoadmapService/Controller; seed com horas.
- Progresso por area (BACKEND/FRONTEND).

### Fase 4 - Metodos de estudo sequenciais (StudyMethod runner) [x]
- Entidades StudyMethod, StudyMethodStep, StudyRun; runner consome questoes/textos em sequencia.
- Reaproveita Pomodoro como etapa FOCUS.
- Endpoints: /api/study-methods, /api/study-methods/{id}/steps, /api/study-runs, /api/study-runs/{id}/advance.

### Fase 5 - LLM restrito a duvidas especificas [x]
- Apenas POST /api/llm/ask (contexto local); remover geracao massiva da ingestao/UI.
- Endpoint: POST /api/llm/ask { question, context }.

### Testes
- Controllers novos no padrao existente; services com Mockito; frontend build.

# Bancos de dados e armazenamento

## 1. Conceito e Problema Resolvido
Bancos de dados e armazenamento resolvem o problema de persistir, consultar e proteger estado de negócio de forma durável, consistente e performática. Um backend sem persistência confiável perde dados em restart, não consegue coordenar múltiplos processos e não oferece auditoria. O tema abrange modelagem relacional, SQL, transações ACID, índices, NoSQL, cache e estratégias de armazenamento, que são o alicerce de qualquer API, worker ou microsserviço. Aplicado incorretamente, gera gargalos de I/O, deadlocks, inconsistências, custos de infraestrutura e incidentes de perda de dados. No ecossistema backend, a decisão de armazenamento afeta latência, escalabilidade, custo e evolução do domínio mais do que a escolha de framework.

## 2. Funcionamento Interno
Em um SGBD relacional como PostgreSQL, dados são organizados em tabelas (heap files) compostas por páginas de tamanho fixo (tipicamente 8 KB). Cada linha (tuple) possui cabeçalho com metadados de visibilidade (MVCC), permitindo que leituras e escritas ocorram sem bloqueio mútuo excessivo. Transações seguem ACID: Atomicidade (tudo ou nada), Consistência (restrições e triggers), Isolamento (níveis de isolamento) e Durabilidade (WAL — Write-Ahead Logging). O WAL grava alterações em log sequencial antes de aplicar nas páginas de dados, garantindo recuperação após crash e replicação.

Índices são estruturas auxiliares, geralmente B-tree, que mapeiam valores de colunas para localizações físicas (TID). A B-tree mantém dados ordenados, permitindo busca, ordenação e range scan em O(log n) no caso médio. Índices compostos seguem a regra do prefixo mais à esquerda: um índice em (a, b) acelera filtros por a ou (a, b), mas não por b isolado. Hash indexes servem para igualdade; GiST/GIN para texto, JSONB e arrays.

O otimizador de consultas (planner) usa estatísticas (pg_statistic) para escolher entre Seq Scan, Index Scan, Bitmap Index Scan, Hash Join, Merge Join e Nested Loop. EXPLAIN (ANALYZE, BUFFERS) revela custo estimado, linhas reais e buffers de I/O. MVCC mantém múltiplas versões de uma linha; VACUUM remove versões mortas (dead tuples) e atualiza o mapa de visibilidade, evitando bloat e transaction ID wraparound. Locks (row-level, table-level, advisory) coordenam concorrência; deadlock detector aborta uma transação vítima após timeout.

NoSQL (MongoDB, Redis) troca garantias transacionais fortes por flexibilidade/escala: documentos BSON, sharding por chave, replicação com consistência eventual. Cache em memória (Redis) usa estruturas (strings, hashes, sorted sets) com TTL, reduzindo carga no banco primário. A camada de aplicação (JPA/Hibernate) mapeia entidades para tabelas, gerencia lazy loading e cache de primeiro nível (Session), mas pode gerar N+1 e lock de longa duração se mal usado.

## 3. Implementação e Exemplo Prático
Cenário: API de pedidos com clientes, pedidos e itens. Precisamos listar pedidos de um cliente com seus itens, garantindo consistência e performance.

DDL (PostgreSQL):
```sql
CREATE TABLE customers (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE
);

CREATE TABLE orders (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES customers(id),
    status VARCHAR(20) NOT NULL,
    total NUMERIC(12,2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE order_items (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    sku VARCHAR(60) NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(12,2) NOT NULL
);

-- Índice para consultas por cliente e status
CREATE INDEX idx_orders_customer_status ON orders(customer_id, status);
-- Índice para itens por pedido
CREATE INDEX idx_order_items_order_id ON order_items(order_id);
```

Entidade JPA:
```java
@Entity
@Table(name = "orders")
public class Order {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    // getters/setters
}
```

Repository com fetch join para evitar N+1:
```java
public interface OrderRepository extends JpaRepository<Order, Long> {
    @Query("""
        SELECT DISTINCT o FROM Order o
        LEFT JOIN FETCH o.items
        WHERE o.customer.id = :customerId
          AND o.status = :status
        ORDER BY o.createdAt DESC
        """)
    List<Order> findWithItemsByCustomerAndStatus(Long customerId, OrderStatus status);
}
```

Service transacional:
```java
@Service
public class OrderService {
    private final OrderRepository repository;

    public OrderService(OrderRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<OrderView> listOrders(Long customerId, OrderStatus status) {
        return repository.findWithItemsByCustomerAndStatus(customerId, status)
                .stream()
                .map(OrderView::from)
                .toList();
    }

    @Transactional
    public Order createOrder(Long customerId, CreateOrderRequest request) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new NotFoundException("Customer not found"));
        Order order = new Order();
        order.setCustomer(customer);
        order.setStatus(OrderStatus.PENDING);
        BigDecimal total = BigDecimal.ZERO;
        for (ItemRequest item : request.items()) {
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setSku(item.sku());
            oi.setQuantity(item.quantity());
            oi.setUnitPrice(item.unitPrice());
            order.getItems().add(oi);
            total = total.add(item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }
        order.setTotal(total);
        return repository.save(order); // INSERT order + items em uma transação
    }
}
```

Passo a passo:
1. O controller recebe a requisição e valida o DTO (Bean Validation).
2. O service abre transação (@Transactional) e busca o cliente; se não existir, lança exceção e faz rollback.
3. Cria a entidade Order e seus OrderItem; a associação bidirecional mantém consistência em memória.
4. O Hibernate gera INSERT para order, obtém o ID gerado, depois INSERT para cada item, tudo na mesma transação.
5. Commit grava no WAL e torna as alterações visíveis conforme nível de isolamento.
6. Na leitura, o fetch join gera um único SQL com JOIN, evitando N+1; o índice (customer_id, status) acelera o filtro e a ordenação por created_at pode usar índice adicional se necessário.
7. Consultas de análise (relatórios) devem usar projeções/DTOs e, se pesadas, rodar em réplica read-only ou materialized view.

## 4. Boas Práticas e Padrões de Arquitetura
- Modelagem normalizada até 3NF para OLTP; desnormalize apenas com medição e propósito (read models/CQRS).
- Sempre defina chaves primárias surrogate (BIGSERIAL/UUID) e chaves estrangeiras com ON DELETE apropriado.
- Crie índices com base em padrões reais de consulta (EXPLAIN), não por palpite; remova índices não usados.
- Use transações curtas e nível de isolamento adequado (READ COMMITTED padrão; SERIALIZABLE para invariantes críticos).
- Evite lógica de negócio no banco além de constraints e triggers simples; domínio na aplicação.
- Paginação com keyset (WHERE id > ? ORDER BY id LIMIT ?) em vez de OFFSET em tabelas grandes.
- Separe leitura e escrita quando necessário (CQRS, réplicas read-only, materialized views).
- Cache (Redis) com TTL curto e invalidação explícita; nunca cache sem estratégia de expiração.
- Migrations versionadas (Flyway/Liquibase) e nunca alterar schema manualmente em produção.
- Connection pooling (HikariCP) com tamanho baseado em CPU/IO, não arbitrário.
- Observabilidade: métricas de conexões, latência de queries, slow query log, lock waits.
- Segurança: prepared statements/ORM, least privilege por role, criptografia em trânsito (TLS) e em repouso quando exigido, backup testado.

## 5. Erros Comuns e Trade-offs
- N+1 queries: causa explosão de round-trips; mitigar com fetch join, entity graphs ou DTO projections.
- Índices excessivos: aceleram leitura mas penalizam escrita e consomem espaço; cada índice é um trade-off.
- Transações longas: aumentam lock contention, bloat e risco de deadlock; mantenha curtas.
- Uso de SELECT * e carregamento de entidades completas em listagens: desperdiça I/O e memória.
- Ignorar cardinalidade/estatísticas: planner escolhe planos ruins; rode ANALYZE após cargas grandes.
- Abuso de ORM lazy loading em loops: gera queries implícitas; prefira queries explícitas.
- Cache incoerente: dados stale; defina TTL e invalidação; aceite eventual consistency quando apropriado.
- NoSQL prematuro: perde joins e transações; use quando modelo flexível/escala horizontal justificar.
- UUID como PK em B-tree pode causar fragmentação; use UUIDv7 ou sequencial quando possível.
- OFFSET profundo é O(n) na prática; use keyset pagination.
- Lock pessimista em toda operação reduz throughput; prefira otimista (version) para conflitos raros.

## 6. Pontos-Chave de Revisão
- ACID e MVCC garantem consistência e concorrência sem bloqueios excessivos.
- Índices (B-tree) aceleram busca/ordenação, mas custam escrita e espaço.
- EXPLAIN ANALYZE é a ferramenta principal para diagnosticar performance.
- Evite N+1 com fetch join/projeções e transações curtas.
- Paginação por keyset escala melhor que OFFSET.
- Cache exige TTL e estratégia de invalidação.
- NoSQL/Cache são complementos, não substitutos automáticos do relacional.

## 7. Referências de Estudo
- *PostgreSQL Tutorial* (modelagem, SQL, índices, transações)
- *Use The Index, Luke!* (performance e índices)
- *Baeldung* (Spring Data JPA, transações, Hibernate)
- *Roadmap.sh (Backend)* (fundamentos de banco de dados)
- *StrataScratch* e *SQLBolt* (prática de SQL)
- *Martin Fowler* (CQRS, patterns de persistência)
- *System Design Primer* (replicação, sharding, consistência)

## Plano de Enriquecimento de Conteúdo (Estudo)

### Objetivo

Enriquecer o conteúdo de estudo (revisão + entendimento) de forma mensurável, priorizando tópicos com baixa cobertura/acurácia, usando resumos Markdown + entidades estruturadas (Question/Flashcard/Exercise), com seed manual + ingestão + LLM assistido.

### Etapas

#### 1. Métricas de cobertura e gaps [x]
- Estender QuestionService.metrics() com cobertura por tópico (qtd. questões/flashcards/resumos/exercícios).
- Novo endpoint /api/content/gaps listando tópicos abaixo do limiar (ex.: <15 questões, <10 flashcards, <1 exercício).
- Critério de aceite: priorização automática dos 3 piores.
- 
#### 2. Modelo híbrido (entidades) [x]
- Adicionar a Question: difficulty (EASY/MEDIUM/HARD), type, codeSnippet, tags.
- Adicionar a Flashcard: difficulty, tags.
- Nova entidade Exercise (title, description, starterCode, solution, difficulty, topic, tags) + repo/service/controller.
- Migração JPA (ddl-auto) + testes básicos.
- Critério: CRUD funcional e integrado ao frontend.

#### 3. Seed de conteúdo base (curado) [x]
- Expandir StudyContentSeedService e ComprehensiveContentSeedService para incluir questões por dificuldade, flashcards por subtópico e exercícios.
- Idempotência por título (já existe).
- Priorizar tópicos com gaps.
- Critério: cada tópico do roadmap tem ≥1 resumo abrangente, ≥10 flashcards, ≥15 questões (distribuídas), ≥3 exercícios.

#### 4. Ingestão e transformação [x]
- Reaproveitar RssIngestionService/SiteIngestionService/LinkIngestionService.
- Adicionar status de processamento (ingested → summarized → reviewed) e dedup por sourceUrl (já existe upsertByUrl).
- Transformar conteúdo ingerido em resumos/flashcards (heurística com `IngestionTransformationService`).
- Critério: fontes oficiais viram resumos referenciados (`sourceUrl` + `processingStatus`).
- Endpoints: `GET /api/ingestion/summaries?status=`, `POST /api/ingestion/summaries/{id}/review`.

#### 5. Geração assistida (LLM)
- Estender QuestionDraft/TopicBootstrapService com difficulty, type, codeSnippet.
- Fluxo: LLM gera draft → revisão humana → aprovação → vira entidade oficial.
- Grounding no corpus local.
- Critério: endpoint /api/question-drafts funcional para novos tipos.

#### 6. UX de revisão/entendimento no frontend
- Filtros por dificuldade/tipo/tags no StudyPage.
- Aba "Exercícios" com visualização de código.
- Dashboard de cobertura por tópico.
- (Opcional) SRS básico para flashcards.

#### 7. Testes e validação [x]
- Testes para Exercise, métricas de gap, idempotência de seed e transformação de ingestão.
- mvn test verde (88 testes).

### Detalhamento da integração IA (Etapa 5)

#### 1. Prompt JSON (schema rígido)
  Adicionar em LlmService um método generateStructuredQuestions(String context, int count, String difficulty) que monta prompt exigindo apenas JSON:
  Você é gerador de questões de estudo. Use SOMENTE o contexto fornecido.
  Retorne um array JSON válido, sem markdown, com N objetos no formato:
  [
  {
  "text": "pergunta clara e objetiva",
  "options": ["A", "B", "C", "D"],
  "correctAnswer": 0,
  "explanation": "explicação curta fundamentada no contexto",
  "category": "subtópico",
  "difficulty": "EASY|MEDIUM|HARD"
  }
  ]
  Regras:
- 4 alternativas, exatamente uma correta.
  - Não invente informação fora do contexto; se insuficiente, retorne [].
  - difficulty deve ser EASY, MEDIUM ou HARD conforme complexidade.
    Contexto:
    <contexto>
  2. Método no LlmService
  - generateStructuredQuestions(String context, int count, String difficulty):
  - Sanitiza contexto (trunca a ~4000 chars).
  - Chama generate(prompt).
  - Extrai JSON do resultado (regex \[[\s\S]*\]), parse com ObjectMapper.
  - Valida cada item (text não vazio, options size 4, correctAnswer in range, difficulty válido).
  - Retorna List<Map<String,Object>> ou List<QuestionDraftDto>.
  - Se LLM desativado/erro/parse falhar → retorna lista vazia (fallback para drafts genéricos).
  3. Integração no TopicBootstrapService
  - Adicionar dependência LlmService.
  - No bootstrap(topicId, url):
  - Para cada fonte (summary, feed item, document, URL), após obter texto:
  - Se llmService.isEnabled(), chamar generateStructuredQuestions(text, 3, null).
  - Para cada questão gerada, draftService.create(...) com difficulty/category preenchidos.
  - Dedup por texto (já existe existingTexts).
  - Se LLM desativado ou sem resultados → fallback para o comportamento atual (drafts genéricos).
  - Manter idempotência (não duplicar drafts existentes).
  4. Extensão de QuestionDraft
  - Adicionar campos: difficulty (String), codeSnippet (String, opcional), source (String: "LLM", "Summary", "Feed", etc.).
  - Migração JPA (ddl-auto update).
  - QuestionDraftService.create aceitar novos parâmetros.
  - approve propagar difficulty para Question (requer adicionar difficulty em Question).
  5. Extensão de Question
  - Adicionar difficulty (String/enum) e tags (ElementCollection ou String).
  - Migração.
  6. Parser robusto (edge cases)
  - LLM pode retornar markdown com ```json; extrair com regex.
  - Se JSON inválido → tentar reparar (remover trailing commas) ou descartar.
  - Validar correctAnswer range.
  - Limitar text/explanation a 2000 chars (coluna).
  - Timeout (já 120s no LlmService).
  7. Configurações (application.properties)
     studynotify.llm.enabled=false
     studynotify.llm.base-url=http://localhost:11434
     studynotify.llm.model=llama3.1:8b
     studynotify.llm.questions-per-source=3
     studynotify.llm.max-context-chars=4000
  8. Endpoints
  - POST /api/topics/{id}/bootstrap (já existe) → agora usa LLM se habilitado.
  - GET /api/llm/status (já existe) → frontend pode mostrar se IA está ativa.
  - (Opcional) POST /api/llm/questions (já existe) → retorna texto livre; manter para uso manual.
  9. Frontend (StudyPage)
  - Indicador de status do LLM (chama /api/llm/status).
  - Na aba de drafts (se existir UI) mostrar difficulty e source.
  - Filtro por dificuldade no quiz.
  10. Testes
  - LlmService parse: mock de resposta JSON válida/inválida.
  - TopicBootstrapService: com LLM desativado → fallback; com LLM mockado → drafts criados.
  - Idempotência: rodar bootstrap duas vezes não duplica.
  11. Critérios de aceite
  - Com LLM ativo, bootstrap gera ≥1 draft estruturado por fonte disponível.
  - Drafts têm difficulty válido e 4 alternativas.
  - Aprovação cria Question com difficulty preservado.
  - Com LLM desativado, comportamento atual mantido (fallback).
  - mvn test verde.
#### Arquivos a alterar/criar
  - LlmService.java — adicionar generateStructuredQuestions.
  - QuestionDraft.java — novos campos.
  - Question.java — difficulty, tags.
  - QuestionDraftService.java — aceitar novos params.
  - TopicBootstrapService.java — integrar LLM + dedup.
  - QuestionController/QuestionDraftController — propagar campos.
  - application.properties — novas props.
  - StudyPage.tsx — status LLM + filtro dificuldade.
  - Testes correspondentes.

### Riscos/Edge cases

- Ordem de @PostConstruct (beans podem rodar antes dos tópicos); preferir ApplicationRunner ou dependência explícita.
- Encoding/acentuação (já houve problemas); garantir UTF-8.
- LLM indisponível: fallback para seed manual.
- Métricas com zero tentativas: evitar divisão por zero.
- Volume de conteúdo manual: mitigar com geração assistida.
