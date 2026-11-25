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
