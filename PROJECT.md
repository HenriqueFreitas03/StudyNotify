# StudyNotify - Email Notification System

## Project Overview
Spring Boot 3.2.5 application for sending email notifications.

## Current Stack
- **Java**: 17
- **Spring Boot**: 3.2.5
- **Mail**: spring-boot-starter-mail (JavaMailSender)
- **Templates**: spring-boot-starter-thymeleaf
- **Web**: spring-boot-starter-web + validation
- **Persistence**: spring-boot-starter-data-jpa + H2 (in-memory)
- **Resilience**: spring-retry + spring-boot-starter-aop
- **Async**: @EnableAsync / @Async
- **Build**: Maven
- **Test**: JUnit 5 + Mockito + Awaitility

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
│   │   │   │   ├── EmailController.java        # /api/emails/*
│   │   │   │   └── EmailQueueController.java   # /api/emails/queue/*
│   │   │   ├── dto/EmailRequest.java
│   │   │   ├── entity/
│   │   │   │   ├── EmailQueue.java
│   │   │   │   └── EmailStatus.java
│   │   │   ├── repository/EmailQueueRepository.java
│   │   │   ├── scheduler/EmailQueueScheduler.java
│   │   │   └── service/
│   │   │       ├── EmailService.java          # Sync sending + retry + templates
│   │   │       ├── AsyncEmailService.java     # @Async facade
│   │   │       └── EmailQueueService.java     # Queue + persistence
│   │   └── resources/
│   │       ├── application.properties
│   │       └── templates/email/welcome.html
│   └── test/
│       └── java/org/example/
│           ├── AppTest.java             # Context load test
│           └── EmailServiceTest.java    # Email service unit test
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

# H2 (in-memory)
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

## REST API
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/emails/text` | Send plain text email (async) |
| POST | `/api/emails/html` | Send HTML email (async) |
| POST | `/api/emails/template` | Send templated email (async) |
| POST | `/api/emails/queue/text?provider=&scheduledAt=` | Enqueue text email |
| POST | `/api/emails/queue/html?provider=&scheduledAt=` | Enqueue HTML email |
| POST | `/api/emails/queue/template?provider=&scheduledAt=` | Enqueue templated email |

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

## Usage
```java
@Autowired
private AsyncEmailService emailService; // ou EmailService para envio síncrono

// Texto simples
emailService.sendEmail("destino@email.com", "Assunto", "Corpo do email");

// HTML
emailService.sendHtmlEmail("destino@email.com", "Assunto", "<h1>Olá</h1>");

// Template Thymeleaf (templates/email/welcome.html)
emailService.sendTemplatedEmail("destino@email.com", "Assunto", "email/welcome",
        Map.of("name", "Maria", "message", "Bem-vinda!"));

// Usando um provedor SMTP específico
emailService.sendEmail("sendgrid", "destino@email.com", "Assunto", "Corpo");

// Enfileirar para processamento em background (com agendamento opcional)
queueService.enqueueText("default", "destino@email.com", "Assunto", "Corpo",
        LocalDateTime.now().plusHours(1));
```

## Thymeleaf Template Example (`src/main/resources/templates/email/welcome.html`)
```html
<html xmlns:th="http://www.thymeleaf.org">
<body>
    <h1 th:text="'Olá, ' + ${name} + '!'">Olá!</h1>
    <p th:text="${message}">Mensagem padrão.</p>
</body>
</html>
```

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

## Implemented (was Next Steps)
- [x] HTML email support (MimeMessageHelper)
- [x] Email templates (Thymeleaf)
- [x] Async email sending (@Async)
- [x] Retry mechanism for failed sends (Spring Retry)
- [x] REST endpoint for sending emails
- [x] Email queue/persistence (JPA + H2)
- [x] Configuration for multiple SMTP providers
- [x] Email scheduling (scheduler + `scheduledAt`)

## Next Steps (Planned)
- [x] Integration tests for controllers
- [x] Email notifications + checklist trigger (single-user toggle in UI)
- [ ] Ops/metrics (email send counters, health indicators)
- [ ] Production database (PostgreSQL instead of H2)
- [ ] Security on the REST API (API key / OAuth2)
- [ ] More templates (welcome, reminder, digest)