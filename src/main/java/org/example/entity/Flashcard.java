package org.example.entity;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "flashcard", uniqueConstraints = @UniqueConstraint(name = "uk_flashcard_topic_front", columnNames = {"topic_id", "front"}))
public class Flashcard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1000)
    private String front;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String back;

    @Column(name = "difficulty", length = 20)
    private String difficulty = "MEDIUM";

    @ElementCollection
    @jakarta.persistence.CollectionTable(name = "flashcard_tag", joinColumns = @JoinColumn(name = "flashcard_id"))
    @Column(name = "tag", length = 100)
    private List<String> tags = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topic_id")
    private Topic topic;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // SRS (SM-2 simplificado): defaults no banco permitem ddl-auto=update
    // migrar tabelas existentes com registros sem violar NOT NULL.
    @Column(name = "ease_factor", nullable = false, columnDefinition = "double default 2.5")
    private double easeFactor = 2.5;

    @Column(name = "interval_days", nullable = false, columnDefinition = "integer default 0")
    private int intervalDays = 0;

    @Column(name = "due_date")
    private LocalDate dueDate = LocalDate.now();

    @Column(name = "repetitions", nullable = false, columnDefinition = "integer default 0")
    private int repetitions = 0;

    @Column(name = "last_reviewed_at")
    private LocalDateTime lastReviewedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFront() { return front; }
    public void setFront(String front) { this.front = front; }
    public String getBack() { return back; }
    public void setBack(String back) { this.back = back; }
    public String getDifficulty() { return difficulty == null ? "MEDIUM" : difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public List<String> getTags() { if (tags == null) tags = new ArrayList<>(); return tags; }
    public void setTags(List<String> tags) { this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags); }
    public Topic getTopic() { return topic; }
    public void setTopic(Topic topic) { this.topic = topic; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public double getEaseFactor() { return easeFactor; }
    public void setEaseFactor(double easeFactor) { this.easeFactor = easeFactor; }
    public int getIntervalDays() { return intervalDays; }
    public void setIntervalDays(int intervalDays) { this.intervalDays = intervalDays; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public int getRepetitions() { return repetitions; }
    public void setRepetitions(int repetitions) { this.repetitions = repetitions; }
    public LocalDateTime getLastReviewedAt() { return lastReviewedAt; }
    public void setLastReviewedAt(LocalDateTime lastReviewedAt) { this.lastReviewedAt = lastReviewedAt; }
}
