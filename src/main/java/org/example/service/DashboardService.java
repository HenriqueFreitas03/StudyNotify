package org.example.service;

import org.example.dto.DashboardSummary;
import org.example.entity.ChecklistItem;
import org.example.entity.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DashboardService {

    private final ChecklistService checklistService;
    private final ProfileService profileService;

    public DashboardService(ChecklistService checklistService, ProfileService profileService) {
        this.checklistService = checklistService;
        this.profileService = profileService;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary() {
        List<ChecklistItem> items = checklistService.findAll();
        long total = items.size();
        long completed = items.stream().filter(ChecklistItem::isCompleted).count();
        Profile profile = profileService.get();
        return new DashboardSummary(
                profile != null ? profile.getName() : "Henrique",
                0L,
                total,
                completed,
                0L,
                0L,
                0.0,
                0L
        );
    }
}
