package com.textileflow.app.repository;

import com.textileflow.app.domain.ProductionTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductionTaskRepository extends JpaRepository<ProductionTask, Long> {

    @Query("SELECT t FROM ProductionTask t JOIN FETCH t.order LEFT JOIN FETCH t.assignee ORDER BY t.dueDate ASC, t.stageOrder ASC")
    List<ProductionTask> findAllWithOrderAndAssignee();

    @Query("SELECT t FROM ProductionTask t JOIN FETCH t.order LEFT JOIN FETCH t.assignee WHERE t.order.id = :orderId ORDER BY t.stageOrder ASC")
    List<ProductionTask> findByOrderIdOrderByStageOrderAsc(@Param("orderId") Long orderId);

    @Query("SELECT t FROM ProductionTask t JOIN FETCH t.order LEFT JOIN FETCH t.assignee WHERE t.assignee.id = :assigneeId ORDER BY t.dueDate ASC")
    List<ProductionTask> findByAssigneeIdWithOrder(@Param("assigneeId") Long assigneeId);

    long countByAssigneeId(Long assigneeId);

    @Modifying
    @Query("UPDATE ProductionTask t SET t.assignee = null WHERE t.assignee.id = :userId")
    void clearAssignee(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM ProductionTask t WHERE t.order.id = :orderId")
    void deleteAllByOrderId(@Param("orderId") Long orderId);
}
