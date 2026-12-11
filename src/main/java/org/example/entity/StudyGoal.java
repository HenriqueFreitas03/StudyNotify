package org.example.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "study_goal")
public class StudyGoal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "roadmap_slug", length = 120)
    private String roadmapSlug = "backend";

    @Column(name = "daily_minutes", nullable = false)
    private int dailyMinutes = 60;

    @Column(name = "weekly_hours", nullable = false)
    private int weeklyHours = 5;

    @Column(name = "weekly_nodes", nullable = false)
    private int weeklyNodes = 5;

    @Column(name = "daily_pages", nullable = false, columnDefinition = "integer default 6")
    private int dailyPages = 6;

    @Column(name = "daily_questions", nullable = false, columnDefinition = "integer default 10")
    private int dailyQuestions = 10;

    @Column(name = "daily_exercises", nullable = false, columnDefinition = "integer default 1")
    private int dailyExercises = 1;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoadmapSlug() { return roadmapSlug; }
    public void setRoadmapSlug(String roadmapSlug) { this.roadmapSlug = roadmapSlug; }
    public int getDailyMinutes() { return dailyMinutes; }
    public void setDailyMinutes(int dailyMinutes) { this.dailyMinutes = dailyMinutes; }
    public int getWeeklyHours() { return weeklyHours; }
    public void setWeeklyHours(int weeklyHours) { this.weeklyHours = weeklyHours; }
    public int getWeeklyNodes() { return weeklyNodes; }
    public void setWeeklyNodes(int weeklyNodes) { this.weeklyNodes = weeklyNodes; }
    public int getDailyPages() { return dailyPages; }
    public void setDailyPages(int dailyPages) { this.dailyPages = dailyPages; }
    public int getDailyQuestions() { return dailyQuestions; }
    public void setDailyQuestions(int dailyQuestions) { this.dailyQuestions = dailyQuestions; }
    public int getDailyExercises() { return dailyExercises; }
    public void setDailyExercises(int dailyExercises) { this.dailyExercises = dailyExercises; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
