# StudyNotify - Plataforma de Estudos e Notificações

## Status do projeto
- **Estado geral: CONCLUÍDO (escopo planejado implementado).**
- Etapas 1–5, A–J e melhorias E–I: concluídas conforme registro abaixo.
- Itens opcionais/futuros (fora do escopo atual): listados em "Possível Melhoria Futura".
- Este documento mantém o histórico das etapas concluídas para contexto e rastreabilidade.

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
- [x] Roadmap visual estilo roadmap.sh: 5 trilhas (backend, frontend, fundamentos, system-design, engenharia-software-ia), grafo secoes/topicos, vinculo ao Summary, docsUrl oficial, soft-lock, next/progress e aba Roadmap no frontend
- [x] Conteudo de estudo expandido com referencias a documentacao oficial (MDN, Cloudflare, Oracle, Dev.java, PostgreSQL, MongoDB, Redis, OpenAPI, Kafka/RabbitMQ, Spring Security, JWT/OAuth2, OWASP, JUnit/Mockito/Testcontainers, Docker, GitHub Actions, Refactoring Guru, Microservices.io)
- [x] Etapa J: plano de estudo diario persistido (tarefas/progresso), leitura paginada, exercicios concluiveis,
      auto-DONE do no, UI "Hoje"/stepper e cobertura de conteudo por no (`/api/content/coverage/nodes|fill`)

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

### Etapa 1: Estrutura Base Local & Perfil (concluída)
Objetivo: criar a estrutura inicial da plataforma de estudos e centralizar os dados locais.

- [x] **Configuração do Ambiente / Persistência**: persistência local consolidada via JPA + H2 (file-based opcional), seed inicial e evolução para PostgreSQL/Flyway em prod (ver Etapa H).
- [x] **Perfil do Estudante (Henrique)**: modo single-user com perfil Henrique (config/exibição no dashboard); autenticação não necessária no escopo.
- [x] **Dashboard do Estudante**: visão geral de progresso básico (tópicos cadastrados, questões respondidas, taxa de acerto, tempo estudado) na página principal (`/api/dashboard`).
- [x] **Gerenciador de Tópicos/Matérias**: CRUD de disciplinas (`Topic`: id, nome, descrição, cor, createdAt) com endpoints `/api/topics`; seed inicial: Java, Spring Boot, Estrutura de Dados, Arquitetura.

### Etapa 2: Módulo de Resolução de Questões (concluída)
Objetivo: permitir o treino de questões técnicas e de concursos/certificações.

- [x] **Banco de Questões Local**: entidade `Question` (pergunta, alternativas A–D, resposta correta, explicação/gabarito comentado, categoria, tópico) + `QuestionAttempt` (escolha, correto/errado, data).
- [x] **Interface de Resolução**: exibição dinâmica de perguntas, seleção de alternativas, feedback imediato (certo/errado) com gabarito comentado.
- [x] **Métricas e Histórico**: registro de erros/acertos por matéria, taxa de precisão (%) e filtro para re-resolver questões erradas (`/api/questions/wrong`).
- [x] **Endpoints**: `/api/questions` (CRUD), `/api/questions/quiz`, `/api/questions/{id}/answer`, `/api/metrics`.

### Etapa 3: Módulo de Conteúdo e Extração de Resumos (concluída)
Objetivo: ingerir documentos e artigos para estudo sintetizado.

- [x] **Processamento de Documentos Locais**: upload/leitura de `.pdf`, `.md`, `.txt` (multipart `/api/documents/upload`); armazenamento em `./data/uploads`; extração de texto (PDFBox para PDF).
- [x] **Web Scraping / Extrator de Artigos**: entrada de URLs (blogs técnicos, docs oficiais Java/Spring); extração de texto limpo (Jsoup, removendo anúncios/menus/scripts).
- [x] **Resumos & Flashcards**: entidades `Summary`, `Highlight`, `Flashcard` vinculadas a tópicos; leitor de resumos com highlighter e notas.
- [x] **Endpoints**: `/api/documents`, `/api/documents/{id}/text`, `/api/articles/extract`, `/api/summaries`, `/api/flashcards`.

### Etapa 4: Métodos de Estudo e Cronômetros (concluída)
Objetivo: aumentar a produtividade com técnicas comprovadas de foco.

- [x] **Cronômetro Pomodoro Customizável**: tempos configuráveis (ex.: 25 min foco / 5 min descanso), alertas sonoros/visuais de transição; registro de sessões.
- [x] **Técnica Feynman / Bloco de Anotações**: área dedicada para explicar conceitos com próprias palavras ao final de cada sessão (`Note`/Feynman).
- [x] **Planejador de Sessões**: registro do tempo total estudado por matéria/dia (`StudySession`: tópico, início, fim, duração, tipo foco/pausa, notas) e agregações.

### Integrações com infraestrutura existente (concluídas)
- [x] Notificações SSE/e-mail reaproveitadas para lembretes de estudo (horário configurável, gatilho da checklist e lembrete de flashcards devidos).
- [x] Conteúdos (resumos/questões/exercícios) vinculados ao fluxo de estudo pelo roadmap + plano do dia; checklist mantida como apoio/gatilho de notificação.

---

## Possível Melhoria Futura (não prioritária)
- **Geração de Conteúdo com LLM Local**: usar um modelo local (ex.: Ollama/LM Studio) como copiloto de autoria para gerar rascunhos de questões (com alternativas, gabarito comentado e dificuldade) e sugerir trilhas/roadmaps de estudo por tópico. Fluxo proposto: geração de `QuestionDraft` → revisão/aprovação → virar `Question` oficial; roadmap assistido por métricas de desempenho. Requer validação humana, deduplicação e grounding no corpus local (resumos/docs) para evitar alucinações. Considerar apenas após as Etapas 1–4 estarem estáveis.

## Pendências / próximos passos
- Nenhuma pendência obrigatória no escopo atual. O que restar é melhoria opcional (ver "Possível Melhoria Futura").
## Notes
- A notificação inicial pode aparecer logo na inicialização (o scheduler roda com delay 0).
- Para desativar o envio automático de e-mail, basta `studynotify.email.enabled=false`.
- A senha do remetente é uma **App Password**, nunca a senha normal do Gmail. Se vazar, revogue-a no painel do Google e gere outra.
- Persistência: H2 in-memory por padrão; para dados locais persistentes, use `jdbc:h2:file:./data/studynotify`.

---

## Plano de Evolução (concluído / histórico)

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
- *System Design Primer* (replicação, sharding, consistências---

## Plano de Enriquecimento de Conteúdo (CCS) (concluído)

Objetivo: deixar todos os sumarios (curtos e longos) completos e uniformes seguindo o Content Completion Standard (CCS).

### Sumarios existentes (inventario)
- StudyContentSeedService: 44 sumarios curtos por topico (essencial, guia pratico, checklist, guia de estudo, exemplos praticos, referencias) + 4 por topico via seedReading.
- ComprehensiveContentSeedService: 12 sumarios longos "Conteudo Abrangente - <topico>".
- RSS/ingestao: Summary por FeedItem (titulo + texto extraido).

### Secoes minimas (CCS)
1. Visao geral
2. Conceitos-chave
3. Funcionamento interno
4. Exemplo pratico
5. Boas praticas
6. Erros comuns / trade-offs
7. Pontos-chave de revisao
8. Referencias

### Completude (heuristica)
Sumario completo se possuir as 8 secoes CCS como cabecalhos (##), ignorando acentos/caixa e aceitando sufixos
no titulo (ex.: "Erros comuns / trade-offs"). A contagem exibida na UI considera apenas secoes CCS.

### Etapas
- [x] 1. Fase A - Auditoria e metricas (somente leitura) - CONCLUIDA
   - ContentCoverageService + DTO SummaryCompleteness
     - GET /api/content/completeness
- [x] 2. Fase B - Servico de enriquecimento idempotente - CONCLUIDA
   - ContentEnrichmentService (enrichSummary, enrichAll, enrichTopic)
   - ContentTemplateProvider (templates por titulo/topico)
   - Marcador <!-- ccs:v1 --> para idempotencia
   - POST /api/content/enrich, /api/content/enrich/{id}, /api/content/enrich/topic/{id}
- [x] 3. Fase C - Curadoria dos 44 sumarios curtos - CONCLUIDA
   - Converter "essencial/guia/checklist" para versao longa CCS
   - Manter curtos como sub-resumos com link para "Conteudo Abrangente"
   - Conteudo curado por topico em ContentTemplateProvider (12 topicos) e fallback generico
   - Enriquecimento usa secoes ausentes por cabecalho (##), garantindo 8 secoes CCS
- [x] 4. Fase D - Validacao e UX - CONCLUIDA
   - Frontend: botao "Enriquecer"/"Enriquecer todos"/"Reprocessar" + badge de completude
   - Testes: ContentEnrichmentServiceTest, ContentTemplateProviderTest, ContentCoverageServiceTest
     e ContentControllerTest

### Arquivos
- service/ContentEnrichmentService.java
- service/ContentTemplateProvider.java
- dto/SummaryCompleteness.java
- service/ContentCoverageService.java
- controller/ContentController.java
- frontend/src/StudyPage.tsx
- frontend/src/styles.css
- test/.../ContentEnrichmentServiceTest.java
- test/.../ContentTemplateProviderTest.java
- test/.../ContentCoverageServiceTest.java
- test/.../ContentControllerTest.java

### Edge cases
- Idempotencia via marcador; force=true reprocessa.
- Nunca sobrescrever conteudo do usuario; apenas append de secoes ausentes.
- Encoding UTF-8 (corrigir mojibake quando enriquecer, escopo opcional).
- Enriquecimento on-demand, nao no startup automatico.
- CLOB suporta conteudo longo.

### Criterios de aceite
- [x] GET /api/content/completeness lista todos os sumarios com status.
- [x] Apos POST /api/content/enrich, 100% dos sumarios seed atingem CCS.
- [x] Reexecutar enrich nao duplica secoes.
- [x] Testes passam e builds (mvn test, npm run build) sem regressao.

### Validacao
- Fase A/B verificadas: endpoints, DTO, heuristicas e testes existentes estavam consistentes.
- Fase C: textos curados por topico, secoes por cabecalho e link de sub-resumo para o "Conteudo Abrangente".
- Fase D: badge "CCS" e botoes de enriquecimento na aba de resumos; cobertura de testes ampliada.
- Cobertura: ContentEnrichmentServiceTest (9), ContentTemplateProviderTest (3),
  ContentCoverageServiceTest (5), ContentControllerTest (6) e npm run build sem erros.
- Ultima execucao: mvn test com 107 testes, 0 falhas/0 erros; npm run build concluido.


---

## Roadmap visual estilo roadmap.sh (concluído)
Objetivo: evoluir o roadmap atual (flat, por horas) para **multiplos grafos de estudo navegaveis** — Backend, Frontend, Fundamentos, System Design e Engenharia de Software com IA — com progressao recomendada. Cada no e ligado ao resumo interno do assunto; ao clicar, abre-se o painel com o conteudo e, ao final, um link para a documentacao oficial (mesmo comportamento do roadmap.sh, mas direcionado).

### Modelo de dados (RoadmapItem -> grafo)
- `Roadmap` (id, slug, title, description, area): 5 trilhas seed — `backend`, `frontend`, `fundamentos`, `system-design`, `engenharia-software-ia`.
- `RoadmapNode` (id, roadmap, parent, title, description, kind `{SECTION, TOPIC}`, orderIndex, level, hoursEstimated, status `{TODO, IN_PROGRESS, DONE}`, prerequisiteNodeId nullable, summaryId nullable, docsUrl nullable).
- `RoadmapEdge` (opcional) para dependencias que nao sao parent-child (DAG).
- Vinculo `RoadmapNode.summaryId -> Summary` (resumo interno aberto no clique). `RoadmapNode.docsUrl` (fallback `Summary.sourceUrl`) e exibido ao final do resumo como link de documentacao oficial.
- Progresso: `status` + `completedAt`; mantemos `hoursDone`/`completed` do `RoadmapItem` para compatibilidade e recalculamos % por secao/trilha.

### Backend
- `RoadmapService`: `getGraph(slug)`, `nextRecommended(slug)`, `updateNodeStatus(id, status)`, `progressBySection(slug)`.
- `RoadmapController`: `GET /api/roadmaps`, `GET /api/roadmaps/{slug}` (grafo), `POST /api/roadmaps/{slug}/nodes`, `PUT /api/roadmaps/nodes/{id}/status`, `GET /api/roadmaps/{slug}/next`, `GET /api/roadmaps/{slug}/progress`.
- `RoadmapSeedService`: seed idempotente das 5 trilhas (backend, frontend, fundamentos, system-design, engenharia-software-ia) inspiradas no roadmap.sh, mapeando nos para topics/summaries existentes (unicidade por slug/titulo).
- Progressao **soft-lock**: `nextRecommended` = primeiro no TODO/IN_PROGRESS na ordem cujos pre-requisitos estao concluidos; qualquer no pode ser aberto e marcado, mesmo fora de ordem.
- DTO de grafo (nodes + edges) para o frontend, evitando serializar entidades lazy.

### Frontend
- Nova aba "Roadmap" em `StudyPage` renderizando secoes/colunas com conectores (SVG `RoadmapConnector`).
- `RoadmapNode.tsx`: estado (todo/in-progress/done), destaque do "proximo recomendado"; clique abre `Modal` com descricao + botao "Abrir conteudo" que abre o `Summary` interno (fluxo Resumos/Documentos) e, ao final do texto, mostra "Documentacao oficial" (`docsUrl`/`sourceUrl`).
- Barra de progresso por secao e global; legenda de status.
- No sem resumo: exibir "conteudo em preparacao" + acao "Gerar resumo" (reaproveita enriquecimento/LLM) ou link para o topico.
- Responsivo: colunas viram lista vertical < 768px; acessivel por teclado (Enter/Espaco abre o no).

### Etapas incrementais
- [x] Etapa A - Modelo + grafo (backend): `Roadmap`/`RoadmapNode`, DTO, seed idempotente, endpoints GET graph/next/progress; testes de service/controller.
- [x] Etapa B - UI do roadmap: aba, secoes/nos, conectores, modal do assunto e link para o resumo; `npm run build`.
- [x] Etapa C - Progressao: status por no, pre-requisitos/soft-lock, `nextRecommended`, progresso por secao; widget no dashboard.
- [x] Etapa D - Curadoria das 5 trilhas: mapear cada no ao `Summary` existente e ao `docsUrl` oficial, revisar ordem/dependencias conforme roadmap.sh e garantir 100% dos nos com resumo e link. Criar topics/summaries faltantes para System Design e Engenharia de Software com IA quando nao houver base.

### Arquivos previstos
- `entity/Roadmap.java`, `entity/RoadmapNode.java` (+ `RoadmapEdge` se necessario)
- `repository/RoadmapRepository.java`, `repository/RoadmapNodeRepository.java`
- `service/RoadmapService.java` (evoluir), `service/RoadmapSeedService.java`
- `controller/RoadmapController.java` (evoluir), `dto/RoadmapGraph.java`
- `frontend/src/StudyPage.tsx`, `frontend/src/RoadmapView.tsx`, `frontend/src/components/RoadmapNode.tsx`, `frontend/src/styles.css`
- testes: `RoadmapServiceTest`, `RoadmapControllerTest`, `RoadmapSeedServiceTest`

### Edge cases
- Dados antigos de `RoadmapItem` no H2: migrar para nos `TOPIC` sob um `Roadmap` default no seed (idempotente), sem apagar dados.
- No sem summary: nao quebrar a UI; exibir "conteudo em preparacao" (o link oficial, se houver, continua disponivel).
- Soft-lock: permitir abrir/concluir qualquer no; nao bloquear a navegacao.
- `docsUrl` ausente: ocultar o link "Documentacao oficial" sem quebrar o leitor.
- Ciclos em pre-requisitos: validar no service e rejeitar edges que criem ciclo.
- Unicidade de slug/titulo no seed para nao duplicar ao reiniciar.
- `ddl-auto=update`: novos campos nullable/default para nao falhar em bases existentes.
- Resumo deletado: `summaryId` orfao -> fallback por topico e tratamento de 404.

### Criterios de aceite
- [x] `GET /api/roadmaps` lista as 5 trilhas (backend, frontend, fundamentos, system-design, engenharia-software-ia) e cada `GET /api/roadmaps/{slug}` retorna grafo com secoes, nos, ordem, `summaryId` e `docsUrl`.
- [x] Clicar em um no abre o `Summary` interno e, ao final, exibe o link de documentacao oficial.
- [x] "Proximo recomendado" aparece respeitando pre-requisitos, mas qualquer no pode ser aberto (soft-lock).
- [x] Progresso por secao/global reflete DONE/IN_PROGRESS dos nos.
- [x] Seed idempotente das 5 trilhas (rodar N vezes nao duplica) e 100% dos nos com summary; `docsUrl` presente quando houver doc oficial.
- [x] `mvn test` e `npm run build` sem regressoes.

---

## Outras melhorias (concluídas)

### Etapa E - Revisao espacada e retencao [x]
- [x] SRS para flashcards (SM-2 simplificado): `easeFactor`, `intervalDays`, `dueDate`, `repetitions`; `GET /api/flashcards/due` + `POST /api/flashcards/{id}/review`; UI "Revisar hoje" (Errei/Acertei); lembrete devidos via notificacao.
- [x] Questoes adaptativas: priorizar por erro/recencia/nao respondidas no `/api/questions/quiz`.

### Etapa F - Direcionamento de estudo [x]
- [x] Plano diario/semanal: metas por horas e por no do roadmap (`/api/study-plan/goal`), endpoint "Hoje" (`/api/study-plan/today`) com 1 resumo + N questoes + revisao de flashcards + exercicio.
- [x] Dashboard do roadmap: proximo passo, streak e tempo por secao (stats em `/api/study-plan/today`).
- [x] Trilha guiada por no: resumo -> flashcards -> questoes -> exercicio (payload do plano).

### Etapa G - Conteudo e curadoria [x]
- [x] Enriquecimento automatico do resumo do no e da `docsUrl` (`POST /api/roadmaps/{slug}/curate`, idempotente, usa CCS).
- [x] Revisao periodica de links oficiais quebrados (`GET /api/roadmaps/links/check` + agendamento opcional por cron).

### Etapa H - Plataforma e engenharia [x]
- [x] PostgreSQL + Flyway em perfil `prod`; manter H2 no dev (profiles `dev`/`prod`, Flyway no prod).
- [x] API key/OAuth2 no REST e CORS restrito (API key opcional por header/env; CORS por `studynotify.cors.allowed-origins`).
- [x] Testes e observabilidade (suite passando; actuator health/info/metrics/probes).

### Etapa I - UX [x]
- [x] Busca global (topicos, resumos e nos do roadmap) (`/api/search` + UI).
- [x] Atalhos de teclado e acessibilidade no grafo (navegacao por setas/Home/End/Enter/Espaco, roles/aria).
- [x] Exportar progresso/backup local (botao "Exportar progresso" em JSON).



## Etapa J - Fluxo guiado por metas (concluída)
Objetivo: transformar o "Hoje" atual (1 resumo + N questoes + 1 exercicio, sem persistencia de progresso) em um **plano de estudo executavel e mensuravel**, com metas diarias/semanais e progresso por tarefa, ligando de ponta a ponta: no do roadmap -> topico -> resumo -> questoes -> exercicio.

### Problemas atuais
- `RoadmapNode` liga apenas a `Summary` (que pode ter `topic` nulo); questoes/exercicios caem em `findAll` quando o topico nao resolve (pode trazer conteudo de outro tema).
- `StudyPlanService.today()` monta um payload sem progresso, sem persistencia e sem acao de conclusao; a UI nao consome `/api/study-plan/today`.
- Nao existe registro de paginas lidas, exercicios concluidos nem "meta batida no dia".
- Cobertura de conteudo e desigual: nem todo no tem resumo CCS, N questoes e 1 exercicio.

### Modelo de dados
- `RoadmapNode.topic` (FK nullable): vinculo explicito no -> topico; fallback via `Summary.topic`. Permite resolver questoes/exercicios/flashcards por topico sem `findAll`.
- `StudyGoal` (evoluir): `dailyPages` (default 6), `dailyQuestions` (10), `dailyExercises` (1), `weeklyNodes` (5), `dailyMinutes`, `roadmapSlug`.
- `StudyPlan` (1 por dia): id, date, roadmapSlug, nodeId, goalId, status (`PLANNED`/`ACTIVE`/`DONE`), createdAt; unico por (date, roadmapSlug).
- `StudyPlanTask`: id, plan, type (`READ_CONTENT` | `ANSWER_QUESTIONS` | `DO_EXERCISE` | `REVIEW_FLASHCARDS` | `COMPLETE_NODE`), targetCount, progressCount, status (`PENDING`/`IN_PROGRESS`/`DONE`), summaryId, exerciseId, topicId, orderIndex.
- `ReadingProgress`: summaryId (unique), currentPage, totalPages, status (`NOT_STARTED`/`READING`/`DONE`), updatedAt; `totalPages` calculado por `charsPerPage` (default 4000, igual ao frontend).
- `ExerciseCompletion`: exerciseId (unique), completedAt, note/url nullable.

### Backend
- `StudyPlanService` (evoluir): `today(slug)` cria/reaproveita o plano do dia, resolve `nextRecommended`, monta tarefas a partir da meta e devolve `done/target`, `percent` e acoes. `refresh(planId)` recalcula progresso.
- `ReadingProgressService`: `page(summaryId, page)`, `complete(summaryId)`, `progress(summaryId)`; alimenta `READ_CONTENT`.
- `ExerciseCompletionService`: `complete(exerciseId, note)`, `undo(exerciseId)`; alimenta `DO_EXERCISE`.
- Progresso de questoes derivado de `QuestionAttempt` do dia filtrado pelo topico do plano (sem nova tabela).
- Auto-conclusao: todas as tarefas DONE -> no e plano DONE (idempotente; nao rebaixa no ja DONE).
- Endpoints:
  - `GET /api/study-plan/today?slug=` (payload novo: goal, plan, tasks[], progress, nextNode, stats)
  - `POST /api/study-plan/refresh`
  - `POST /api/study-plan/tasks/{id}/progress {delta}` (ajuste manual)
  - `GET|POST /api/reading-progress/{summaryId}`, `POST /api/reading-progress/{summaryId}/complete`
  - `POST /api/exercises/{id}/complete`, `DELETE /api/exercises/{id}/complete`
  - `GET /api/content/coverage` (por no/topico: resumo completo, N questoes, exercicios) e `POST /api/content/coverage/fill`

### Conteudo por tema (mais conteudo)
- Cada no do roadmap deve ter: (a) resumo CCS completo, (b) >= 5 questoes com gabarito comentado, (c) >= 1 exercicio com enunciado/starter/solucao, (d) >= 3 flashcards.
- `CuratedContentSeedService`/`ComprehensiveContentSeedService`: expandir mapas por topico e criar topicos para trilhas sem base (system-design, engenharia-software-ia).
- `RoadmapSeedService`: ao criar no, setar `topic` (criar/reaproveitar topico pelo titulo) alem de `summary`; idempotente.

### Frontend
- Nova aba "Hoje" (ou card fixo no topo): tarefas do plano com barra de progresso, botoes de acao ("Ler conteudo", "Praticar questoes", "Fazer exercicio") e percentual do dia.
- `PaginatedText` reporta a pagina atual (`onPageChange`), persiste via `/api/reading-progress` e expoe "Concluir leitura".
- Modal do no no roadmap: secao "Trilha deste tema" com resumo, N questoes, exercicio e status de cada etapa (stepper).
- Aba Exercicios: "Marcar como concluido" + filtro por topico/no. Aba Resumos: "Pagina X/Y" e "Lido".
- Dashboard: meta do dia (paginas, questoes, exercicios), streak e % do dia.

### Arquivos (criar/alterar)
- entity: `StudyPlan.java`, `StudyPlanTask.java`, `ReadingProgress.java`, `ExerciseCompletion.java`; alterar `RoadmapNode.java` (topic), `StudyGoal.java` (metas).
- repository: `StudyPlanRepository`, `StudyPlanTaskRepository`, `ReadingProgressRepository`, `ExerciseCompletionRepository`.
- service: `StudyPlanService` (evoluir), `ReadingProgressService`, `ExerciseCompletionService`, `ContentCoverageService` (evoluir), `RoadmapSeedService`/`CuratedContentSeedService` (topic + conteudo).
- controller: `StudyPlanController` (evoluir), `ReadingProgressController`, `ExerciseController` (complete), `ContentController` (coverage).
- dto: `StudyPlanToday` (incluir `plan`/`tasks`).
- frontend: `StudyPage.tsx`, `RoadmapView.tsx`, `components/PaginatedText.tsx`, `components/StudyTaskList.tsx` (novo), `styles.css`.
- testes: `StudyPlanServiceTest`, `ReadingProgressServiceTest`, `ExerciseCompletionServiceTest`, `ContentCoverageServiceTest`, `StudyPlanControllerTest`, `RoadmapSeedServiceTest` (vinculo com topico).

### Edge cases
- No sem topico/resumo: plano nao quebra; `READ_CONTENT` vira "conteudo em preparacao" e nao bloqueia as demais tarefas.
- Topico com menos questoes que a meta: `targetCount` ajustado ao disponivel (nunca tarefa impossivel).
- Resumo sem topic: fallback por `node.topic`.
- Leitura: `totalPages` muda se o conteudo for enriquecido -> recalcular e limitar `currentPage`.
- Plano de outro dia: `today` cria novo plano; o anterior fica como historico e nao e recriado.
- Tentativas de questao fora do dia/topico nao contam.
- Duplicidade: `ExerciseCompletion` unico por exerciseId, `ReadingProgress` unico por summaryId, `StudyPlan` unico por (date, slug).
- Seed idempotente: rodar N vezes nao duplica topicos, nos, resumos, questoes, exercicios.
- Nao rebaixar no DONE; concluir plano nao desmarca tarefas.

### Etapas incrementais
- [x] J1 - Modelo e vinculos: `RoadmapNode.topic`, metas em `StudyGoal`, entities/repos, compatibilidade `ddl-auto=update`. Testes unitarios.
- [x] J2 - Plano do dia: `StudyPlanService.today` com tarefas e progresso; endpoints GET/POST; testes de service/controller.
- [x] J3 - Progresso de execucao: reading/exercise/questoes (attempts) e auto-DONE do no; testes.
- [x] J4 - UI "Hoje" + stepper no roadmap + leitor com paginas; `npm run build`.
- [x] J5 - Cobertura de conteudo: 100% dos nos com resumo CCS + 5 questoes + 1 exercicio + 3 flashcards; endpoint coverage/fill; testes.

### Implementacao (J)
- `RoadmapNode.topic` + `RoadmapSeedService` vincula/cria o topico de cada no (idempotente).
- Plano persistido: `StudyPlan` unico por (data, trilha) + `StudyPlanTask` (READ_CONTENT, ANSWER_QUESTIONS,
  DO_EXERCISE, REVIEW_FLASHCARDS, COMPLETE_NODE) com `targetCount`/`progressCount`/`status`.
- Progresso: `ReadingProgress` (paginas), `ExerciseCompletion` (unico por exercicio) e `QuestionAttempt` do dia/topico
  (sem nova tabela). `COMPLETE_NODE` nao bloqueia a propria conclusao: quando as demais tarefas estao DONE o no e
  marcado DONE (idempotente, nunca rebaixa no ja DONE).
- Endpoints: `GET /api/study-plan/today`, `POST /api/study-plan/refresh`,
  `POST /api/study-plan/tasks/{id}/progress`, `GET|POST /api/reading-progress[/{summaryId}]`,
  `POST /api/reading-progress/{summaryId}/complete`, `POST|DELETE /api/exercises/{id}/complete`,
  `GET /api/exercises/completions`, `GET /api/content/coverage/nodes`, `POST /api/content/coverage/fill`.
- Frontend: aba "Hoje" com tarefas e barras de progresso, leitor com pagina atual/Concluir leitura, exercicios
  com concluir/reabrir, badge de leitura nos resumos, stepper "Trilha deste tema" no modal do roadmap e meta do dia
  no dashboard.
- `ContentCoverageService.fillNodeCoverage()` e idempotente: garante topico/resumo (CCS via enriquecimento),
  >=5 questoes, >=1 exercicio e >=3 flashcards por no, usando conteudo curado quando existir e fallback generico.

### Criterios de aceite
- [x] `GET /api/study-plan/today` retorna plano persistido com tarefas, `target`, `progress`, `percent` e acoes.
- [x] Ler N paginas atualiza `READ_CONTENT` e persiste entre recargas/restart.
- [x] Responder N questoes do topico do dia atualiza `ANSWER_QUESTIONS` (somente tentativas do dia/topico).
- [x] Concluir o exercicio designado atualiza `DO_EXERCISE`.
- [x] Todas as tarefas DONE -> no vira DONE e plano vira DONE (idempotente).
- [x] Relatorio de coverage mostra 100% dos nos com resumo CCS, >= 5 questoes e >= 1 exercicio.
- [x] `mvn test` (156 testes) e `npm run build` sem regressao.
---


---

## Etapa K - Conte?do profundo + atividade do dia integrada ao roadmap (PLANEJADA)

Objetivo: dar mais profundidade ao conte?do e fazer da "Atividade do dia" o caminho principal de execu??o por roadmap, sem perder a consulta avulsa de conte?do.

### Problema atual (confirmado no c?digo)
- `StudyPlanService` cria plano por (dia, `roadmapSlug`) e resolve 1 n? (next recommended). Tarefas atuais: `READ_CONTENT`, `ANSWER_QUESTIONS`, `DO_EXERCISE` (1 exerc?cio), `REVIEW_FLASHCARDS`, `COMPLETE_NODE`.
- O n? conclui quando as demais tarefas concluem (bom), mas o pacote de estudo do n? ? raso: 1 resumo + quest?es por t?pico + 1 exerc?cio; n?o h? crit?rio de quiz (acerto), n?o h? conjunto guiado por n?, n?o h? trilha de atividades por roadmap al?m do next node.
- Conte?do existe, mas a profundidade/consist?ncia por n? ? desigual; busca (`/api/search`) ? simples (topics/summaries/nodes, filtro por texto em mem?ria) e n?o cobre exerc?cios/quest?es/flashcards.
- H? risco de conte?do "solto" sem contexto quando `topicId` falta (j? mitigado parcialmente), e de exerc?cios/quest?es gen?ricas.

### Resultado esperado
- Cada roadmap tem sua atividade do dia (plano do dia vinculado ao slug do roadmap selecionado).
- O usu?rio completa o roadmap principalmente pelas atividades do dia (ler + praticar + responder + revisar), n?o s? marcando documenta??o.
- Cada n? TOPIC vira um "Study Pack" completo e consult?vel avulso.
- Conte?do mais profundo (documenta??o/guia), com exemplos, erros comuns, refer?ncias oficiais e pr?tica.

### Modelo alvo (incremental)

#### K1 ? Study Pack por n? (conte?do)
- `RoadmapNode` (j? tem `summaryId`, `topicId`, `docsUrl`): manter como ?ncora.
- Novo (a definir, m?nimo): `StudyPack`/metadados por n? OU conven??o por `topicId` + `nodeId` sem nova tabela complexa.
  - Op??o preferida (incremental): **n?o criar entidade nova**; usar `topicId` do n? como chave do pacote e armazenar composi??o por consultas + metas.
  - Opcional (se necess?rio): `StudyActivityTemplate` (nodeId, type, target, minScore, order) ? s? se a regra por meta global n?o bastar.
- Conte?do m?nimo por n? TOPIC (coverage):
  - 1 resumo principal CCS aprofundado (se??es: vis?o geral, conceitos-chave, como funciona, exemplo pr?tico, erros comuns/trade-offs, quando usar/evitar, checklist, refer?ncias oficiais).
  - 1 guia r?pido/checklist (pode ser se??o/bloco do resumo ou summary separado vinculado ao t?pico).
  - >= 8 quest?es (misto: conceito/cen?rio/armadilha) com explica??o.
  - >= 5 flashcards.
  - >= 2 exerc?cios (1 guiado + 1 aplica??o) com enunciado, crit?rios, dica/solu??o.
  - `docsUrl` oficial v?lida.

#### K2 ? Atividade do dia por roadmap (execu??o)
- `StudyPlan` j? ? por (data, `roadmapSlug`): manter; expor sele??o de roadmap na UI "Hoje".
- Expandir tarefas do plano por n?:
  - `READ_CONTENT` (resumo principal; progresso por p?ginas).
  - `PRACTICE_FLASHCARDS` / `REVIEW_FLASHCARDS` (revis?o SRS do t?pico).
  - `ANSWER_QUESTIONS` (quiz do n?/t?pico; registrar acertos/total do dia).
  - `DO_EXERCISE` (1..N exerc?cios do n?; rastrear conclus?o por exerc?cio).
  - `REFLECT_NOTE` (opcional, a definir) ou checklist de compreens?o.
  - `COMPLETE_NODE` (s? quando crit?rios m?nimos cumpridos).
- Crit?rios de conclus?o do n? (configur?veis, defaults):
  - leitura conclu?da;
  - >= X quest?es respondidas no dia para o t?pico do n?;
  - >= Y% de acerto no quiz do n? (a definir; default inicial poss?vel: sem m?nimo r?gido, apenas registrado) ? marcar como "a definir".
  - >= 1 exerc?cio conclu?do;
  - revis?o de flashcards devidos conclu?da (ou 0 devidos).
- `StudyPlanService`: montar tarefas com base no pacote real do n? (contagens dispon?veis), registrar progresso por fonte (reading/question attempts/exercise completions/flashcard reviews).

#### K3 ? Conte?do avulso e busca
- Manter conte?do consult?vel fora do plano: p?ginas/abas de Resumos, Quest?es, Flashcards, Exerc?cios, Roadmap.
- Evoluir `/api/search?q=` para busca unificada com tipo (`summary|question|flashcard|exercise|node|topic`) e filtros simples (`topicId`, `roadmapSlug`, `difficulty`).
- UI: busca global com agrupamento por tipo e a??o ("abrir", "praticar", "adicionar ao plano" ? a??o de adicionar a definir).

### Arquivos a criar/alterar (previs?o)

Backend:
- `src/main/java/org/example/service/StudyPlanService.java` ? montar tarefas por pacote do n?; crit?rios de conclus?o; suporte a m?ltiplos exerc?cios/quiz por n?.
- `src/main/java/org/example/entity/StudyPlanTask.java` ? (se necess?rio) campos para meta extra (`minScore`/`metadata`/`targetExerciseCount`) ou tipo novo; manter compatibilidade `ddl-auto=update`.
- `src/main/java/org/example/entity/StudyPlanTaskItem.java` (opcional) ? itens filhos (exerc?cio/quest?o) quando 1 task precisar rastrear N itens.
- `src/main/java/org/example/repository/StudyPlanTaskItemRepository.java` (opcional).
- `src/main/java/org/example/controller/StudyPlanController.java` ? endpoint de plano por roadmap/data, concluir item, resumo do dia.
- `src/main/java/org/example/service/ContentCoverageService.java` ? ampliar coverage por n?: quest?es por n?, exerc?cios por n?, flashcards por n?, docsUrl, profundidade CCS.
- `src/main/java/org/example/service/CuratedContentSeedService.java` / `ContentSeedWriter.java` / `*SeedService` ? ampliar conte?do curado por t?pico/n? (mais quest?es/exerc?cios/flashcards/resumos profundos).
- `src/main/java/org/example/controller/SearchController.java` ? filtros/tipos; incluir exerc?cios/quest?es/flashcards.
- `src/main/java/org/example/dto/*` ? DTOs de plano/pack/busca (evitar expor entidades lazy).
- `src/main/resources/db/migration/*` (prod) ? migration Flyway apenas se houver novo campo/tabela.

Frontend:
- `frontend/src/StudyPage.tsx` ? aba "Hoje" por roadmap; checklist de atividades; estado de conclus?o; acesso avulso.
- `frontend/src/RoadmapView.tsx` ? mostrar pacote do n? (resumo, quest?es, exerc?cios, flashcards, docs) e CTA "estudar no plano do dia".
- `frontend/src/api.ts` ? novos endpoints/filtros.
- `frontend/src/styles.css` ? estilos dos novos blocos.

Documenta??o/planejamento:
- `PROJECT.md` (este plano).
- Nota Obsidian `Projetos/StudyNotify.md` (status/a??es).

### Etapas de implementa??o (incrementais)
- [ ] K0 ? Levantamento/contrato: mapear payload atual do "Hoje" e da UI; definir crit?rios m?nimos de conclus?o do n? (a definir com usu?rio).
- [ ] K1 ? Cobertura de conte?do por n?: ampliar `ContentCoverageService` para medir pack completo por n?; relat?rio por roadmap.
- [ ] K2 ? Curadoria/seed de conte?do profundo: completar n?s priorit?rios (backend/fundamentos primeiro, a definir) com resumo CCS profundo + quest?es + exerc?cios + flashcards + docsUrl.
- [ ] K3 ? Plano do dia por roadmap: UI seleciona roadmap; `StudyPlanService` gera tarefas do pacote do n?; m?ltiplos exerc?cios/quest?es rastre?veis.
- [ ] K4 ? Conclus?o por atividades: completar n? via crit?rios (n?o s? leitura); exibir progresso claro (x/y, % acerto).
- [ ] K5 ? Busca avulsa unificada: filtros por tipo/t?pico/roadmap; abrir/praticar conte?do fora do plano.
- [ ] K6 ? QA/valida??o: testes service/controller, `mvn test`, `npm run build`, valida??o manual do fluxo "Hoje -> n? -> concluir -> pr?ximo".

### Edge cases
- N? sem `topicId`/summary/exerc?cios: plano deve degradar com seguran?a (tarefas indispon?veis marcadas como sem alvo, sem bloquear outras).
- Roadmap sem pr?ximo n? (todos DONE): "Hoje" mostra estado conclu?do + op??o de revis?o/refor?o.
- Quest?es/exerc?cios insuficientes: `targetCount` limitado ao dispon?vel; coverage aponta lacuna.
- Troca de roadmap no "Hoje": n?o misturar tarefas do plano de outro slug/data.
- Conclus?o duplicada/idempotente: reabrir/refresh n?o duplica contagem nem rebaixa n? DONE.
- Conte?do avulso vs plano: praticar fora do "Hoje" pode contar para o progresso? (a definir; default sugerido: contar tentativas/conclus?es do dia por t?pico do n?).
- Migra??o Flyway/H2: novos campos nullable/default; sem quebrar dados existentes.
- Busca em mem?ria pode ficar pesada com mais entidades: avaliar pagina??o/consulta por reposit?rio.
- Encoding/mojibake em textos seed: manter UTF-8.

### Crit?rios de aceite
- [ ] Selecionar um roadmap em "Hoje" gera/mostra plano do dia daquele roadmap.
- [ ] O plano do dia mostra pacote do n? atual: resumo, quest?es, flashcards e exerc?cios com progresso.
- [ ] Concluir as atividades requeridas marca o n? como DONE e avan?a o pr?ximo recomendado.
- [ ] Cada n? TOPIC dos roadmaps priorizados atinge metas m?nimas de conte?do (summary CCS + quest?es + flashcards + exerc?cios + docsUrl).
- [ ] Busca global encontra conte?do avulso por tipo (incluindo quest?es/exerc?cios/flashcards) e permite abrir/praticar.
- [ ] `mvn test` e `npm run build` passam; sem regress?o no fluxo atual.

### Riscos / decis?es em aberto
- Crit?rio de acerto m?nimo no quiz para concluir n?: a definir.
- Contar pr?tica avulsa no progresso do dia: a definir (sugest?o: sim, quando t?pico/n? coincide).
- Modelar itens por tarefa (`StudyPlanTaskItem`) vs. c?lculo por consultas: a definir conforme necessidade de rastreio por exerc?cio.
- Prioridade de trilhas para curadoria profunda: a definir (sugest?o: fundamentos/backend primeiro).
