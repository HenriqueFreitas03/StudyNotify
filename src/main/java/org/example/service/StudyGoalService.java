package org.example.service;

import org.example.entity.StudyGoal;
import org.example.repository.StudyGoalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class StudyGoalService {
    private final StudyGoalRepository repository;

    public StudyGoalService(StudyGoalRepository repository) {
        this.repository = repository;
    }

    public StudyGoal get() {
        return repository.findTopByOrderByIdAsc().orElseGet(() -> {
            StudyGoal g = new StudyGoal();
            return repository.save(g);
        });
    }

    @Transactional
    public StudyGoal update(String roadmapSlug, Integer dailyMinutes, Integer weeklyHours, Integer weeklyNodes) {
        StudyGoal g = get();
        if (roadmapSlug != null && !roadmapSlug.isBlank()) g.setRoadmapSlug(roadmapSlug.trim());
        if (dailyMinutes != null && dailyMinutes > 0) g.setDailyMinutes(dailyMinutes);
        if (weeklyHours != null && weeklyHours > 0) g.setWeeklyHours(weeklyHours);
        if (weeklyNodes != null && weeklyNodes > 0) g.setWeeklyNodes(weeklyNodes);
        g.setUpdatedAt(LocalDateTime.now());
        return repository.save(g);
    }
}
