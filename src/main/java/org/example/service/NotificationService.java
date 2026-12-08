package org.example.service;

import org.example.entity.ChecklistItem;
import org.example.repository.ChecklistItemRepository;
import org.example.repository.FlashcardRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    public record Notification(long id, String title, String message, LocalDateTime createdAt) {}

    private final ChecklistItemRepository checklistRepository;
    private final EmailQueueService emailQueueService;
    private final FlashcardRepository flashcardRepository;
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final AtomicReference<Notification> active = new AtomicReference<>();
    private final AtomicLong counter = new AtomicLong();
    private volatile LocalTime notificationTime;

    @Value("${studynotify.notification.title:Hora de estudar!}")
    private String title;

    @Value("${studynotify.notification.message:Você tem uma notificação de estudo pendente. Marque a tarefa da checklist para desativá-la.}")
    private String message;

    @Value("${studynotify.email.enabled:false}")
    private boolean emailEnabled;

    @Value("${studynotify.email.to:}")
    private String emailTo;

    @Value("${studynotify.notifications.enabled:true}")
    private boolean notificationsEnabled;

    @Value("${studynotify.notification.time:}")
    private String notificationTimeRaw;

    public NotificationService(ChecklistItemRepository checklistRepository,
                               EmailQueueService emailQueueService,
                               FlashcardRepository flashcardRepository) {
        this.checklistRepository = checklistRepository;
        this.emailQueueService = emailQueueService;
        this.flashcardRepository = flashcardRepository;
    }

    @jakarta.annotation.PostConstruct
    public void init() {
        if (notificationTimeRaw != null && !notificationTimeRaw.isBlank()) {
            try { this.notificationTime = LocalTime.parse(notificationTimeRaw.trim()); }
            catch (Exception ignored) { this.notificationTime = null; }
        }
    }

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));
        Notification current = active.get();
        if (current != null) {
            send(emitter, "notification", current);
        }
        return emitter;
    }

    public void tick() {
        if (!notificationsEnabled) {
            return;
        }
        Notification current = active.get();
        if (current != null) {
            broadcast("notification", current);
            return;
        }
        Notification n = new Notification(counter.incrementAndGet(), title, buildMessage(), LocalDateTime.now());
        active.set(n);
        broadcast("notification", n);
        sendEmail(n);
        log.info("New study notification #{} broadcast to {} client(s)", n.id(), emitters.size());
    }

    @Scheduled(cron = "0 * * * * *")
    public void scheduledCheck() {
        if (!notificationsEnabled) {
            return;
        }
        LocalTime now = LocalTime.now().withSecond(0).withNano(0);

        // Global notification time (if configured)
        if (notificationTime != null && notificationTime.equals(now) && active.get() == null) {
            fireNotification();
        }

        // Per-checklist-item notification times
        for (ChecklistItem item : checklistRepository.findAll()) {
            if (!item.isNotificationEnabled()) continue;
            LocalTime t = item.getNotificationTime();
            if (t == null || !t.equals(now)) continue;
            if (active.get() != null) continue;
            fireNotification();
            break;
        }
    }

    private void fireNotification() {
        Notification n = new Notification(counter.incrementAndGet(), title, buildMessage(), LocalDateTime.now());
        active.set(n);
        broadcast("notification", n);
        sendEmail(n);
        log.info("Scheduled study notification #{} broadcast to {} client(s)", n.id(), emitters.size());
    }

    private String buildMessage() {
        try {
            long due = flashcardRepository == null ? 0 : flashcardRepository.countDue(java.time.LocalDate.now());
            if (due > 0) {
                return message + " Voce tem " + due + " flashcard(s) para revisar hoje.";
            }
        } catch (Exception ignored) {
        }
        return message;
    }

    private void sendEmail(Notification n) {
        if (!emailEnabled || emailTo == null || emailTo.isBlank()) {
            return;
        }
        try {
            String html = "<h1>" + n.title() + "</h1>" +
                    "<p>" + n.message() + "</p>" +
                    "<p><a href=\"http://localhost:8080\">Acesse o site e marque a tarefa 'gatilho' na checklist para parar de receber estes emails.</a></p>";
            emailQueueService.enqueueHtml(emailTo, n.title(), html);
        } catch (Exception e) {
            log.warn("Failed to queue email for {}: {}", emailTo, e.getMessage());
        }
    }

    public boolean dismissActive() {
        Notification n = active.getAndSet(null);
        if (n == null) {
            return false;
        }
        broadcast("dismiss", n.id());
        for (ChecklistItem item : checklistRepository.findByTriggerTrue()) {
            item.setCompleted(false);
            checklistRepository.save(item);
        }
        log.info("Notification #{} dismissed", n.id());
        return true;
    }

    public Notification getActive() {
        return active.get();
    }

    public boolean isEmailEnabled() {
        return emailEnabled;
    }

    public void setEmailEnabled(boolean enabled) {
        this.emailEnabled = enabled;
    }

    public String getEmailTo() {
        return emailTo;
    }

    public boolean isNotificationsEnabled() {
        return notificationsEnabled;
    }

    public void setNotificationsEnabled(boolean enabled) {
        this.notificationsEnabled = enabled;
    }

    public String getNotificationTime() {
        return notificationTime == null ? "" : notificationTime.toString();
    }

    public void setNotificationTime(String time) {
        if (time == null || time.isBlank()) {
            this.notificationTime = null;
        } else {
            this.notificationTime = LocalTime.parse(time.trim());
        }
    }

    private void broadcast(String event, Object data) {
        for (SseEmitter emitter : emitters) {
            send(emitter, event, data);
        }
    }

    private void send(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data));
        } catch (IOException | IllegalStateException e) {
            emitters.remove(emitter);
            try { emitter.complete(); } catch (Exception ignored) { }
        }
    }
}