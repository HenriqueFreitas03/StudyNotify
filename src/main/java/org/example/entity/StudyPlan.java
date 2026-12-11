package org.example.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Plano de estudo de um dia (um por trilha). Persistido para permitir progresso
 * mensuravel entre recargas/restarts.
 */
@Entity
@Table(name = "study_plan",
        uniqueConstraints = @UniqueConstraint(name = "uk_study_plan_date_slug", columnNames = {"plan_date", "roadmap_slug"}))
public class StudyPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_date", nullable = false)
    private LocalDate planDate = LocalDate.now();

    @Column(name = "roadmap_slug", nullable = false, length = 120)
    private String roadmapSlug = "backend";

    @Column(name = "node_id")
    private Long nodeId;

    @Column(name = "goal_id")
    private Long goalId;

    @Column(nullable = false, length = 20)
    private String status = "PLANNED";

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDate getPlanDate() { return planDate; }
    public void setPlanDate(LocalDate planDate) { this.planDate = planDate; }
    public String getRoadmapSlug() { return roadmapSlug; }
    public void setRoadmapSlug(String roadmapSlug) { this.roadmapSlug = roadmapSlug; }
    public Long getNodeId() { return nodeId; }
    public void setNodeId(Long nodeId) { this.nodeId = nodeId; }
    public Long getGoalId() { return goalId; }
    public void setGoalId(Long goalId) { this.goalId = goalId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
