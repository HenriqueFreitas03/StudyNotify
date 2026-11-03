package org.example.service;

import org.example.entity.ChecklistItem;
import org.example.repository.ChecklistItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.List;

@Service
public class ChecklistService {

    private final ChecklistItemRepository repository;
    private final NotificationService notificationService;

    public ChecklistService(ChecklistItemRepository repository, NotificationService notificationService) {
        this.repository = repository;
        this.notificationService = notificationService;
    }

    @jakarta.annotation.PostConstruct
    public void seed() {
        if (repository.count() == 0) {
            ChecklistItem a = new ChecklistItem();
            a.setLabel("Revisar anotações da aula");
            a.setTrigger(false);
            a.setNotificationEnabled(true);
            repository.save(a);

            ChecklistItem b = new ChecklistItem();
            b.setLabel("Fazer exercícios práticos");
            b.setTrigger(false);
            b.setNotificationEnabled(true);
            repository.save(b);

            ChecklistItem c = new ChecklistItem();
            c.setLabel("Confirmar estudo (desativa a notificação)");
            c.setTrigger(true);
            c.setNotificationEnabled(true);
            repository.save(c);
        }
    }

    public List<ChecklistItem> findAll() {
        return repository.findAll();
    }

    @Transactional
    public ChecklistItem create(String label, boolean trigger) {
        return create(label, trigger, (java.time.LocalTime) null, true);
    }

    @Transactional
    public ChecklistItem create(String label, boolean trigger, LocalTime notificationTime, boolean notificationEnabled) {
        ChecklistItem item = new ChecklistItem();
        item.setLabel(label);
        item.setTrigger(trigger);
        item.setNotificationTime(notificationTime);
        item.setNotificationEnabled(notificationEnabled);
        return repository.save(item);
    }

    @Transactional
    public ChecklistItem create(String label, boolean trigger, String notificationTime, boolean notificationEnabled) {
        LocalTime t = parseTime(notificationTime);
        return create(label, trigger, t, notificationEnabled);
    }

    @Transactional
    public ChecklistItem toggle(Long id) {
        ChecklistItem item = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Checklist item not found: " + id));
        boolean nowCompleted = !item.isCompleted();
        item.setCompleted(nowCompleted);
        repository.save(item);
        if (nowCompleted && item.isTrigger()) {
            notificationService.dismissActive();
        }
        return item;
    }

    @Transactional
    public ChecklistItem updateNotification(Long id, Boolean enabled, String time) {
        ChecklistItem item = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Checklist item not found: " + id));
        if (enabled != null) {
            item.setNotificationEnabled(enabled);
        }
        if (time != null) {
            if (time.isBlank()) {
                item.setNotificationTime(null);
            } else {
                item.setNotificationTime(parseTime(time));
            }
        }
        return repository.save(item);
    }

    @Transactional
    public ChecklistItem toggleNotification(Long id) {
        ChecklistItem item = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Checklist item not found: " + id));
        item.setNotificationEnabled(!item.isNotificationEnabled());
        return repository.save(item);
    }

    @Transactional
    public void delete(Long id) {
        repository.deleteById(id);
    }

    private static LocalTime parseTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return LocalTime.parse(value.trim());
    }
}