# StudyNotify — Guia de Uso

Sistema web de notificações de estudo: exibe notificações periódicas no navegador (via SSE) e, opcionalmente, envia e-mail de lembrete. As notificações só são desativadas quando o usuário marca a tarefa "gatilho" na checklist.

## Pré-requisitos

- Java 17
- Maven
- (Opcional, para e-mail) Conta Gmail com verificação em duas etapas (2FA) ativada

## Configuração do e-mail (remetente x destinatário)

O sistema usa **dois papéis** de e-mail:

| Papel | Propriedade | Descrição |
|-------|-------------|-----------|
| **Remetente** | `spring.mail.username` / `spring.mail.password` | Conta Gmail que **envia** a notificação. Precisa de uma **App Password** (não a senha normal). |
| **Destinatário** | `studynotify.email.to` | E-mail que **recebe** a notificação. Pode ser o mesmo do remetente ou outro. |

### Como gerar a App Password (remetente)

1. Ative a **verificação em duas etapas** na conta Google.
2. Acesse **Conta Google → Segurança → Senhas de app**.
3. Escolha "E-mail" e "Outro (nome personalizado)" → digite `StudyNotify`.
4. Copie a senha de 16 caracteres gerada (ex.: `abcd efgh ijkl mnop`).

> A App Password é usada **no lugar** da senha normal. A senha normal continua sendo só para você entrar no Gmail no navegador.

### Variáveis de ambiente (recomendado)

```bash
export MAIL_USERNAME=seu-email@gmail.com
export MAIL_PASSWORD=abcd efgh ijkl mnop
```

Se não definir, o sistema usa os valores padrão do `application.properties` (`seu-email@gmail.com` / `sua-senha-de-app`), que não funcionam de fato.

### Ajustes no `application.properties`

```properties
# --- SMTP (remetente) ---
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${MAIL_USERNAME:seu-email@gmail.com}
spring.mail.password=${MAIL_PASSWORD:sua-senha-de-app}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.mail.properties.mail.smtp.starttls.required=true

# --- Destinatário da notificação (single user) ---
studynotify.email.enabled=true            # liga o envio automático de e-mail
studynotify.email.to=destino@email.com    # quem recebe a notificação

# --- Notificações web ---
studynotify.notification.interval-ms=30000   # intervalo entre notificações (ms)
studynotify.notification.title=Hora de estudar!
studynotify.notification.message=Você tem uma notificação de estudo pendente...
```

## Execução (backend)

```bash
mvn spring-boot:run
```

Backend API em `http://localhost:8080` (CORS habilitado para o frontend).

## Execução (frontend)

```bash
cd frontend
npm install
npm run dev
```

Frontend em `http://localhost:5173` (proxy `/api` → backend). Build de produção: `npm run build`.

## Funcionalidades

### Checklist de estudo
- `GET /api/checklist` — lista itens
- `POST /api/checklist` — cria item (`{ "label": "...", "trigger": true/false }`)
- `PUT /api/checklist/{id}/toggle` — marca/desmarca item (se for "gatilho" e for marcado, desativa a notificação ativa)
- `DELETE /api/checklist/{id}` — remove item

### Notificações (SSE)
- `GET /api/notifications/stream` — stream de eventos (notification / dismiss)
- `POST /api/notifications/dismiss` — desativa a notificação ativa

### Configuração de e-mail
- `GET /api/email-config` — retorna `{ enabled, email }`
- `POST /api/email-config/toggle` — `{ "enabled": true/false }`

### Envio de e-mails (API)
- `POST /api/emails/text` — `{ "to", "subject", "text" }`
- `POST /api/emails/html` — `{ "to", "subject", "htmlContent" }`
- `POST /api/emails/template` — `{ "to", "subject", "templateName", "variables" }`

### Fila de e-mails (processamento assíncrono)
- `POST /api/emails/queue/text?provider=&scheduledAt=`
- `POST /api/emails/queue/html?provider=&scheduledAt=`
- `POST /api/emails/queue/template?provider=&scheduledAt=`

A fila é processada a cada 5s pelo scheduler. Status: `PENDING` → `SENT` / `FAILED`.

## Como funciona a notificação

1. A cada `interval-ms`, o sistema gera uma notificação (se não houver uma ativa).
2. Ela é enviada para o navegador via SSE e exibida como popup.
3. Se `studynotify.email.enabled=true`, um e-mail HTML é enfileirado para `studynotify.email.to`.
4. A notificação **não pode ser fechada manualmente** — só desaparece quando o usuário marca a tarefa "gatilho" na checklist.
5. Ao marcar a tarefa gatilho, `dismissActive()` é chamado: a notificação é removida, a tarefa gatilho é desmarcada e os clientes SSE recebem o evento `dismiss`.

## Testes

```bash
mvn test
```

## Observações

- A notificação inicial pode aparecer logo na inicialização (o scheduler roda com delay 0).
- Para desativar o envio automático de e-mail, basta `studynotify.email.enabled=false`.
- A senha do remetente é uma **App Password**, nunca a senha normal do Gmail. Se vazar, revogue-a no painel do Google e gere outra.