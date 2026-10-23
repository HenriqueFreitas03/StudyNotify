package org.example.service;

import org.example.entity.ChecklistItem;
import org.example.repository.ChecklistItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
            repository.save(a);

            ChecklistItem b = new ChecklistItem();
            b.setLabel("Fazer exercícios práticos");
            b.setTrigger(false);
            repository.save(b);

            ChecklistItem c = new ChecklistItem();
            c.setLabel("Confirmar estudo (desativa a notificação)");
            c.setTrigger(true);
            repository.save(c);
        }
    }

    public List<ChecklistItem> findAll() {
        return repository.findAll();
    }

    @Transactional
    public ChecklistItem create(String label, boolean trigger) {
        ChecklistItem item = new ChecklistItem();
        item.setLabel(label);
        item.setTrigger(trigger);
        return repository.save(item);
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
    public void delete(Long id) {
        repository.deleteById(id);
    }
}