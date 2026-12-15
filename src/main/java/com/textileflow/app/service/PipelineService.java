package com.textileflow.app.service;

import com.textileflow.app.domain.*;
import com.textileflow.app.domain.enums.*;
import com.textileflow.app.dto.PortalDtos.*;
import com.textileflow.app.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class PipelineService {

    private final ProductionOrderRepository orderRepo;
    private final ProductionTaskRepository taskRepo;
    private final UserAccountRepository userRepo;
    private final AppNotificationRepository notificationRepo;
    private final StageOutputLogRepository outputLogRepo;
    private final BillingInvoiceRepository invoiceRepo;

    public PipelineService(
            ProductionOrderRepository orderRepo,
            ProductionTaskRepository taskRepo,
            UserAccountRepository userRepo,
            AppNotificationRepository notificationRepo,
            StageOutputLogRepository outputLogRepo,
            BillingInvoiceRepository invoiceRepo) {
        this.orderRepo = orderRepo;
        this.taskRepo = taskRepo;
        this.userRepo = userRepo;
        this.notificationRepo = notificationRepo;
        this.outputLogRepo = outputLogRepo;
        this.invoiceRepo = invoiceRepo;
    }

    @Transactional(readOnly = true)
    public List<OrderDto> listOrders(OrderStatus statusFilter) {
        List<ProductionOrder> orders = statusFilter == null
                ? orderRepo.findAllByOrderByDueDateAsc()
                : orderRepo.findByStatusOrderByDueDateAsc(statusFilter);
        List<ProductionTask> allTasks = taskRepo.findAllWithOrderAndAssignee();
        Map<Long, List<TaskDto>> byOrder = new HashMap<>();
        for (ProductionTask t : allTasks) {
            byOrder.computeIfAbsent(t.getOrder().getId(), k -> new ArrayList<>()).add(toTaskDto(t));
        }
        return orders.stream()
                .map(o -> toOrderDto(o, byOrder.getOrDefault(o.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderDto getOrder(Long id) {
        ProductionOrder order = orderRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        List<TaskDto> stages = taskRepo.findByOrderIdOrderByStageOrderAsc(id).stream()
                .map(this::toTaskDto)
                .toList();
        return toOrderDto(order, stages);
    }

    @Transactional
    public OrderDto createOrder(OrderRequest req) {
        ProductionOrder order = new ProductionOrder();
        order.setName(req.name().trim());
        order.setDescription(req.description() != null && !req.description().isBlank()
                ? req.description().trim()
                : req.quantityMeters() + " m of " + req.name().trim().toLowerCase());
        order.setQuantityMeters(req.quantityMeters());
        order.setDueDate(req.dueDate());
        order.setStatus(req.status() != null ? req.status() : OrderStatus.NOT_STARTED);
        order.setProgressPercent(order.getStatus() == OrderStatus.COMPLETED ? 100 : 0);
        order = orderRepo.save(order);

        if (req.createDefaultStages()) {
            createDefaultStages(order);
        }
        return getOrder(order.getId());
    }

    private void createDefaultStages(ProductionOrder order) {
        LocalDate end = order.getDueDate();
        LocalDate start = LocalDate.now().isBefore(end.minusDays(20)) ? LocalDate.now() : end.minusDays(20);
        long span = Math.max(5, ChronoUnit.DAYS.between(start, end));

        ProductionStage[] stages = ProductionStage.values();
        for (int i = 0; i < stages.length; i++) {
            ProductionStage stage = stages[i];
            LocalDate stageDue = (i == stages.length - 1)
                    ? end
                    : start.plusDays(Math.round(((i + 1) / (double) stages.length) * span));
            ProductionTask task = new ProductionTask();
            task.setOrder(order);
            task.setStage(stage);
            task.setStageOrder(stage.getStepOrder());
            task.setTargetMeters(order.getQuantityMeters());
            task.setCompletedMeters(0);
            task.setDueDate(stageDue);
            task.setStatus(TaskStatus.NOT_STARTED);
            task.setAssignee(defaultAssignee(stage));
            taskRepo.save(task);
        }
    }

    private UserAccount defaultAssignee(ProductionStage stage) {
        UserRole role = switch (stage) {
            case YARN_SUPPLY -> UserRole.SUPPLIER;
            case DYEING -> UserRole.DYER;
            case WEAVING -> UserRole.WEAVER;
            case FINISHING -> UserRole.GARMENT_UNIT;
            case RETAIL -> UserRole.RETAILER;
        };
        return userRepo.findByRoleOrderByNameAsc(role).stream().findFirst().orElse(null);
    }

    @Transactional
    public OrderDto updateOrder(Long id, OrderRequest req) {
        ProductionOrder order = orderRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        order.setName(req.name().trim());
        if (req.description() != null) {
            order.setDescription(req.description().trim());
        }
        order.setQuantityMeters(req.quantityMeters());
        order.setDueDate(req.dueDate());
        if (req.status() != null) {
            order.setStatus(req.status());
            if (req.status() == OrderStatus.COMPLETED) {
                order.setProgressPercent(100);
            }
        }
        orderRepo.save(order);
        recalculateAndCascade(order.getId());
        return getOrder(order.getId());
    }

    @Transactional
    public void deleteOrder(Long id) {
        ProductionOrder order = orderRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        List<ProductionTask> tasks = taskRepo.findByOrderIdOrderByStageOrderAsc(id);
        Set<Long> affectedUserIds = new HashSet<>();
        for (ProductionTask t : tasks) {
            if (t.getAssignee() != null) affectedUserIds.add(t.getAssignee().getId());
        }
        invoiceRepo.clearOrder(id);
        taskRepo.deleteAll(tasks);
        taskRepo.flush();
        orderRepo.delete(order);
        orderRepo.flush();
        affectedUserIds.forEach(uid -> userRepo.findById(uid).ifPresent(this::refreshEmployeeStatus));
    }

    @Transactional(readOnly = true)
    public List<TaskDto> listTasks(ProductionStage stageFilter) {
        return taskRepo.findAllWithOrderAndAssignee().stream()
                .filter(t -> stageFilter == null || t.getStage() == stageFilter)
                .map(this::toTaskDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskDto> listTasksForUser(Long userId) {
        return taskRepo.findByAssigneeIdWithOrder(userId).stream()
                .map(this::toTaskDto)
                .toList();
    }

    @Transactional
    public TaskDto assignTask(AssignTaskRequest req) {
        ProductionOrder order = orderRepo.findById(req.orderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        UserAccount assignee = req.assigneeId() != null
                ? userRepo.findById(req.assigneeId()).orElseThrow(() -> new IllegalArgumentException("Employee not found"))
                : null;

        ProductionTask task = new ProductionTask();
        task.setOrder(order);
        task.setAssignee(assignee);
        task.setStage(req.stage());
        task.setStageOrder(req.stage().getStepOrder());
        task.setTargetMeters(req.targetMeters());
        task.setCompletedMeters(0);
        task.setDueDate(req.dueDate());
        task.setStatus(req.dueDate().isBefore(LocalDate.now()) ? TaskStatus.DELAYED : TaskStatus.NOT_STARTED);
        task.setUpdatedAt(LocalDateTime.now());
        task = taskRepo.save(task);

        recalculateAndCascade(order.getId());
        refreshEmployeeStatus(assignee);
        return toTaskDto(task);
    }

    @Transactional
    public TaskDto reassignOrUpdateTask(Long taskId, Long assigneeId, LocalDate dueDate, Integer targetMeters) {
        ProductionTask task = taskRepo.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found"));
        UserAccount previous = task.getAssignee();
        if (assigneeId != null) {
            task.setAssignee(userRepo.findById(assigneeId)
                    .orElseThrow(() -> new IllegalArgumentException("Employee not found")));
        } else {
            task.setAssignee(null);
        }
        if (dueDate != null) task.setDueDate(dueDate);
        if (targetMeters != null && targetMeters > 0) task.setTargetMeters(targetMeters);
        syncTaskStatus(task);
        task.setUpdatedAt(LocalDateTime.now());
        taskRepo.save(task);

        recalculateAndCascade(task.getOrder().getId());
        refreshEmployeeStatus(previous);
        refreshEmployeeStatus(task.getAssignee());
        return toTaskDto(task);
    }

    @Transactional
    public void deleteTask(Long taskId) {
        ProductionTask task = taskRepo.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found"));
        Long orderId = task.getOrder().getId();
        UserAccount assignee = task.getAssignee();
        taskRepo.delete(task);
        recalculateAndCascade(orderId);
        refreshEmployeeStatus(assignee);
    }

    @Transactional
    public TaskDto updateTaskProgress(Long taskId, UpdateTaskProgressRequest req, UserAccount actor) {
        ProductionTask task = taskRepo.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found"));
        if (!actor.getRole().isAdmin()) {
            if (task.getAssignee() == null || !Objects.equals(task.getAssignee().getId(), actor.getId())) {
                throw new AccessDeniedException("You can only update your own tasks");
            }
        }

        int prev = task.getCompletedMeters();
        int next = Boolean.TRUE.equals(req.markDone())
                ? task.getTargetMeters()
                : Math.min(task.getTargetMeters(), Math.max(0, req.completedMeters()));

        if (task.getStartedAt() == null && next > 0) {
            task.setStartedAt(LocalDateTime.now());
        }
        task.setCompletedMeters(next);
        task.setUpdatedAt(LocalDateTime.now());

        if (next >= task.getTargetMeters()) {
            task.setStatus(TaskStatus.DONE);
            task.setCompletedDate(LocalDate.now());
        } else {
            task.setCompletedDate(null);
            syncTaskStatus(task);
        }
        taskRepo.save(task);

        int delta = next - prev;
        if (delta > 0) {
            StageOutputLog log = new StageOutputLog();
            LocalDate today = LocalDate.now();
            log.setStage(task.getStage());
            log.setEmployee(actor);
            log.setRecordedDate(today);
            log.setMonthIndex(today.getMonthValue());
            log.setYearValue(today.getYear());
            log.setMonthLabel(today.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            log.setOutputMeters(delta);
            outputLogRepo.save(log);
        }

        emitTaskNotification(task, actor, next, prev);
        recalculateAndCascade(task.getOrder().getId());
        refreshEmployeeStatus(task.getAssignee());
        return toTaskDto(task);
    }

    private void syncTaskStatus(ProductionTask task) {
        if (task.getCompletedMeters() >= task.getTargetMeters()) {
            task.setStatus(TaskStatus.DONE);
            return;
        }
        if (task.getDueDate().isBefore(LocalDate.now())) {
            task.setStatus(TaskStatus.DELAYED);
        } else if (task.getCompletedMeters() > 0) {
            task.setStatus(TaskStatus.IN_PROGRESS);
        } else {
            task.setStatus(TaskStatus.NOT_STARTED);
        }
    }

    @Transactional
    public void recalculateAndCascade(Long orderId) {
        ProductionOrder order = orderRepo.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        List<ProductionTask> stages = taskRepo.findByOrderIdOrderByStageOrderAsc(orderId);
        if (stages.isEmpty()) return;

        LocalDate today = LocalDate.now();
        LocalDate prevDate = null;
        boolean anyDelayed = false;
        boolean anyStarted = false;
        boolean allDone = true;
        int totalPct = 0;

        for (ProductionTask stageTask : stages) {
            if (stageTask.getStatus() != TaskStatus.DONE) allDone = false;
            if (stageTask.getCompletedMeters() > 0 || stageTask.getStatus() == TaskStatus.DONE) anyStarted = true;

            if (stageTask.getStatus() != TaskStatus.DONE && stageTask.getDueDate().isBefore(today)) {
                stageTask.setStatus(TaskStatus.DELAYED);
            }
            if (stageTask.getStatus() == TaskStatus.DELAYED) anyDelayed = true;

            if (prevDate != null && stageTask.getStatus() != TaskStatus.DONE) {
                LocalDate minAllowed = prevDate.plusDays(4);
                if (stageTask.getDueDate().isBefore(minAllowed)) {
                    stageTask.setDueDate(minAllowed);
                    syncTaskStatus(stageTask);
                    taskRepo.save(stageTask);
                }
            }

            if (stageTask.getStatus() == TaskStatus.DONE) {
                prevDate = stageTask.getCompletedDate() != null ? stageTask.getCompletedDate() : stageTask.getDueDate();
            } else {
                prevDate = stageTask.getDueDate().isBefore(today) ? today : stageTask.getDueDate();
            }

            int pct = stageTask.getTargetMeters() > 0
                    ? (int) Math.round((stageTask.getCompletedMeters() * 100.0) / stageTask.getTargetMeters())
                    : 0;
            totalPct += Math.min(100, pct);
        }

        ProductionTask lastStage = stages.get(stages.size() - 1);
        if (lastStage.getDueDate().isAfter(order.getDueDate())) {
            order.setDueDate(lastStage.getDueDate());
        }

        order.setProgressPercent(allDone ? 100 : Math.round(totalPct / (float) stages.size()));
        if (allDone) {
            order.setStatus(OrderStatus.COMPLETED);
        } else if (anyDelayed || order.getDueDate().isBefore(today)) {
            order.setStatus(OrderStatus.DELAYED);
        } else if (anyStarted) {
            order.setStatus(OrderStatus.ON_TRACK);
        } else {
            order.setStatus(OrderStatus.NOT_STARTED);
        }
        orderRepo.save(order);
    }

    public void refreshEmployeeStatus(UserAccount user) {
        if (user == null || user.getRole().isAdmin()) return;
        List<ProductionTask> tasks = taskRepo.findByAssigneeIdWithOrder(user.getId());
        boolean hasDelayed = tasks.stream().anyMatch(t -> t.getStatus() == TaskStatus.DELAYED);
        boolean hasOpen = tasks.stream().anyMatch(t -> t.getStatus() != TaskStatus.DONE);
        if (hasDelayed) user.setStatus(EmployeeStatus.DELAYED);
        else if (hasOpen) user.setStatus(EmployeeStatus.ACTIVE);
        else user.setStatus(EmployeeStatus.IDLE);
        userRepo.save(user);
    }

    private void emitTaskNotification(ProductionTask task, UserAccount actor, int nextMeters, int prevMeters) {
        AppNotification n = new AppNotification();
        n.setActor(actor);
        n.setActorNameSnapshot(actor.getName());
        n.setSubtext(task.getOrder().getName());
        if (task.getStatus() == TaskStatus.DONE) {
            n.setType(NotificationType.TASK_DONE);
            n.setBadgeLabel(NotificationType.TASK_DONE.getLabel());
            n.setMessage(actor.getName() + " finished " + task.getOrder().getName());
        } else {
            n.setType(NotificationType.UPDATE);
            n.setBadgeLabel(NotificationType.UPDATE.getLabel());
            String verb = prevMeters == 0
                    ? "started " + task.getStage().getLabel().toLowerCase()
                    : "reported " + nextMeters + " m " + task.getStage().getLabel().toLowerCase();
            n.setMessage(actor.getName() + " " + verb);
        }
        notificationRepo.save(n);
    }

    public OrderDto toOrderDto(ProductionOrder o, List<TaskDto> stages) {
        return new OrderDto(
                o.getId(), o.getName(), o.getDescription(), o.getQuantityMeters(),
                o.getDueDate(), o.getProgressPercent(), o.getStatus(), o.getStatus().getLabel(), stages
        );
    }

    public TaskDto toTaskDto(ProductionTask t) {
        int pct = t.getTargetMeters() > 0
                ? (int) Math.min(100, Math.round((t.getCompletedMeters() * 100.0) / t.getTargetMeters()))
                : 0;
        boolean overdue = t.getStatus() != TaskStatus.DONE && t.getDueDate().isBefore(LocalDate.now());
        return new TaskDto(
                t.getId(), t.getOrder().getId(), t.getOrder().getName(), t.getOrder().getDescription(),
                t.getAssignee() != null ? t.getAssignee().getId() : null,
                t.getAssignee() != null ? t.getAssignee().getName() : "Unassigned",
                t.getStage(), t.getStage().getLabel(), t.getStageOrder(),
                t.getTargetMeters(), t.getCompletedMeters(), pct,
                t.getDueDate(), t.getCompletedDate(), t.getStatus(), t.getStatus().getLabel(), overdue
        );
    }
}
