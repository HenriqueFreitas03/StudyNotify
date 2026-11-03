package org.example.controller;

import org.example.entity.ChecklistItem;
import org.example.service.ChecklistService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/checklist")
public class ChecklistController {

    private final ChecklistService service;

    public ChecklistController(ChecklistService service) {
        this.service = service;
    }

    @GetMapping
    public List<ChecklistItem> list() {
        return service.findAll();
    }

    @PostMapping
    public ChecklistItem create(@RequestBody Map<String, Object> body) {
        String label = String.valueOf(body.getOrDefault("label", "")).trim();
        boolean trigger = Boolean.parseBoolean(String.valueOf(body.getOrDefault("trigger", "false")));

        Object timeObj = body.get("notificationTime");
        if (timeObj == null) timeObj = body.get("notifyAt");
        if (timeObj == null) timeObj = body.get("time");
        Object enabledObj = body.get("notificationEnabled");
        if (enabledObj == null) enabledObj = body.get("notificationsEnabled");
        if (enabledObj == null) enabledObj = body.get("notify");

        boolean hasNotifFields = timeObj != null || enabledObj != null;
        if (!hasNotifFields) {
            return service.create(label, trigger);
        }
        String time = timeObj == null ? null : String.valueOf(timeObj);
        boolean enabled = enabledObj == null ? true : Boolean.parseBoolean(String.valueOf(enabledObj));
        return service.create(label, trigger, time, enabled);
    }

    @PutMapping("/{id}/toggle")
    public ChecklistItem toggle(@PathVariable("id") Long id) {
        return service.toggle(id);
    }

    @PutMapping("/{id}/notification")
    public ChecklistItem updateNotification(@PathVariable("id") Long id, @RequestBody Map<String, Object> body) {
        Boolean enabled = null;
        Object enabledObj = body.get("enabled");
        if (enabledObj == null) enabledObj = body.get("notificationEnabled");
        if (enabledObj == null) enabledObj = body.get("notificationsEnabled");
        if (enabledObj != null) {
            enabled = Boolean.parseBoolean(String.valueOf(enabledObj));
        }
        String time = null;
        if (body.containsKey("time")) time = String.valueOf(body.get("time"));
        else if (body.containsKey("notificationTime")) time = String.valueOf(body.get("notificationTime"));
        else if (body.containsKey("notifyAt")) time = String.valueOf(body.get("notifyAt"));
        return service.updateNotification(id, enabled, time);
    }

    @PutMapping("/{id}/toggle-notification")
    public ChecklistItem toggleNotification(@PathVariable("id") Long id) {
        return service.toggleNotification(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}