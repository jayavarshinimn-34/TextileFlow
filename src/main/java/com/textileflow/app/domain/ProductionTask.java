package com.textileflow.app.domain;

import com.textileflow.app.domain.enums.ProductionStage;
import com.textileflow.app.domain.enums.TaskStatus;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "tf_tasks")
public class ProductionTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private ProductionOrder order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private UserAccount assignee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private ProductionStage stage;

    @Column(nullable = false)
    private int stageOrder;

    @Column(nullable = false)
    private int targetMeters;

    @Column(nullable = false)
    private int completedMeters = 0;

    @Column(nullable = false)
    private LocalDate dueDate;

    private LocalDate completedDate;

    private LocalDateTime startedAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private TaskStatus status = TaskStatus.NOT_STARTED;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ProductionOrder getOrder() { return order; }
    public void setOrder(ProductionOrder order) { this.order = order; }
    public UserAccount getAssignee() { return assignee; }
    public void setAssignee(UserAccount assignee) { this.assignee = assignee; }
    public ProductionStage getStage() { return stage; }
    public void setStage(ProductionStage stage) { this.stage = stage; }
    public int getStageOrder() { return stageOrder; }
    public void setStageOrder(int stageOrder) { this.stageOrder = stageOrder; }
    public int getTargetMeters() { return targetMeters; }
    public void setTargetMeters(int targetMeters) { this.targetMeters = targetMeters; }
    public int getCompletedMeters() { return completedMeters; }
    public void setCompletedMeters(int completedMeters) { this.completedMeters = completedMeters; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public LocalDate getCompletedDate() { return completedDate; }
    public void setCompletedDate(LocalDate completedDate) { this.completedDate = completedDate; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }
}
