package org.example.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Tarefa executavel de um {@link StudyPlan}. O tipo e mantido como String para
 * compatibilidade com ddl-auto=update; valores em {@code StudyPlanService}.
 */
@Entity
@Table(name = "study_plan_task")
public class StudyPlanTask {

    public static final String TYPE_READ_CONTENT = "READ_CONTENT";
    public static final String TYPE_ANSWER_QUESTIONS = "ANSWER_QUESTIONS";
    public static final String TYPE_DO_EXERCISE = "DO_EXERCISE";
    public static final String TYPE_REVIEW_FLASHCARDS = "REVIEW_FLASHCARDS";
    public static final String TYPE_COMPLETE_NODE = "COMPLETE_NODE";

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_DONE = "DONE";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private StudyPlan plan;

    @Column(nullable = false, length = 40)
    private String type;

    @Column(name = "target_count", nullable = false)
    private int targetCount = 0;

    @Column(name = "progress_count", nullable = false)
    private int progressCount = 0;

    @Column(nullable = false, length = 20)
    private String status = STATUS_PENDING;

    @Column(name = "summary_id")
    private Long summaryId;

    @Column(name = "exercise_id")
    private Long exerciseId;

    @Column(name = "topic_id")
    private Long topicId;

    /** No do roadmap a que esta tarefa pertence (Etapa L2; null = plano legado). */
    @Column(name = "node_id")
    private Long nodeId;

    /** Nota minima (%) exigida em ANSWER_QUESTIONS; 0 = sem bloqueio por acerto. */
    @Column(name = "min_score")
    private int minScore = 0;

    @Column(name = "order_index", nullable = false)
    private int orderIndex = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public StudyPlan getPlan() { return plan; }
    public void setPlan(StudyPlan plan) { this.plan = plan; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public int getTargetCount() { return targetCount; }
    public void setTargetCount(int targetCount) { this.targetCount = targetCount; }
    public int getProgressCount() { return progressCount; }
    public void setProgressCount(int progressCount) { this.progressCount = progressCount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getSummaryId() { return summaryId; }
    public void setSummaryId(Long summaryId) { this.summaryId = summaryId; }
    public Long getExerciseId() { return exerciseId; }
    public void setExerciseId(Long exerciseId) { this.exerciseId = exerciseId; }
    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
    public Long getNodeId() { return nodeId; }
    public void setNodeId(Long nodeId) { this.nodeId = nodeId; }
    public int getMinScore() { return minScore; }
    public void setMinScore(int minScore) { this.minScore = minScore; }
    public int getOrderIndex() { return orderIndex; }
    public void setOrderIndex(int orderIndex) { this.orderIndex = orderIndex; }
}
