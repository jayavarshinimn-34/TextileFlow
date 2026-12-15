package com.textileflow.app.dto;

import com.textileflow.app.domain.enums.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class PortalDtos {

    public record OrderDto(
            Long id,
            String name,
            String description,
            int quantityMeters,
            LocalDate dueDate,
            int progressPercent,
            OrderStatus status,
            String statusLabel,
            List<TaskDto> stages
    ) {}

    public record OrderRequest(
            @NotBlank String name,
            String description,
            @Min(1) int quantityMeters,
            @NotNull LocalDate dueDate,
            OrderStatus status,
            boolean createDefaultStages
    ) {}

    public record TaskDto(
            Long id,
            Long orderId,
            String orderName,
            String orderDescription,
            Long assigneeId,
            String assigneeName,
            ProductionStage stage,
            String stageLabel,
            int stageOrder,
            int targetMeters,
            int completedMeters,
            int progressPercent,
            LocalDate dueDate,
            LocalDate completedDate,
            TaskStatus status,
            String statusLabel,
            boolean overdue
    ) {}

    public record AssignTaskRequest(
            @NotNull Long orderId,
            Long assigneeId,
            @NotNull ProductionStage stage,
            @Min(1) int targetMeters,
            @NotNull LocalDate dueDate
    ) {}

    public record UpdateTaskProgressRequest(
            @Min(0) int completedMeters,
            Boolean markDone
    ) {}

    public record EmployeeDto(
            Long id,
            String name,
            String email,
            String phone,
            UserRole role,
            String roleLabel,
            long taskCount,
            EmployeeStatus status,
            String statusLabel
    ) {}

    public record EmployeeRequest(
            @NotBlank String name,
            @NotBlank String email,
            String phone,
            @NotNull UserRole role,
            EmployeeStatus status,
            String password
    ) {}

    public record MaterialDto(
            Long id,
            String name,
            ProductionStage stage,
            String stageLabel,
            String unit,
            int receivedQty,
            int usedQty,
            int leftQty,
            int neededQty,
            MaterialStatus status,
            String statusLabel
    ) {}

    public record MaterialRequest(
            @NotBlank String name,
            @NotNull ProductionStage stage,
            @NotBlank String unit,
            @Min(0) int receivedQty,
            @Min(0) int usedQty,
            @Min(0) int neededQty
    ) {}

    public record MaterialAdjustmentRequest(
            int addReceivedQty,
            int addUsedQty,
            Integer setNeededQty
    ) {}

    public record ChatThreadDto(
            Long id,
            String title,
            String subtitle,
            boolean groupThread,
            String lastMessagePreview,
            LocalDateTime lastMessageAt,
            String relativeTime
    ) {}

    public record ChatMessageDto(
            Long id,
            Long threadId,
            Long senderId,
            String senderName,
            boolean mine,
            String content,
            LocalDateTime sentAt,
            String timeLabel
    ) {}

    public record SendMessageRequest(@NotBlank String content) {}

    public record CreateThreadRequest(
            @NotBlank String title,
            String subtitle,
            boolean groupThread
    ) {}

    public record NotificationDto(
            Long id,
            NotificationType type,
            String badgeLabel,
            String message,
            String subtext,
            String actorName,
            boolean readFlag,
            LocalDateTime createdAt,
            String relativeTime
    ) {}

    public record UpdateProfileRequest(
            @NotBlank String name,
            @NotBlank String email,
            String phone
    ) {}

    public record UpdatePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank String newPassword
    ) {}

    public record UpdatePreferencesRequest(
            boolean alertOverdueTasks,
            boolean alertShortages,
            boolean sendDailySummary,
            Integer productionGoalTarget
    ) {}

    public record CalendarEventDto(
            Long taskId,
            Long orderId,
            String title,
            String orderName,
            String assigneeName,
            ProductionStage stage,
            String stageLabel,
            LocalDate dueDate,
            TaskStatus status,
            String statusLabel
    ) {}

    public record StageMonthlyPoint(String month, int meters) {}

    public record StageOutputSeries(
            ProductionStage stage,
            String stageLabel,
            int totalMeters,
            List<StageMonthlyPoint> monthly
    ) {}

    public record DeadlineItemDto(
            Long taskId,
            String stageLabel,
            String orderName,
            String assigneeName,
            LocalDate dueDate,
            String dueLabel,
            String groupLabel
    ) {}

    public record DashboardResponse(
            int activeOrders,
            int employeesCount,
            int overdueTasks,
            int currentTasks,
            int achievedMeters,
            int targetMeters,
            int goalPercent,
            List<StageOutputSeries> outputByStage,
            List<DeadlineItemDto> upcomingDeadlines,
            List<NotificationDto> latestUpdates
    ) {}

    public record StageTargetProgress(
            ProductionStage stage,
            String stageLabel,
            int percent,
            int completedMeters,
            int targetMeters
    ) {}

    public record PersonWorkload(
            Long employeeId,
            String name,
            int percent,
            long activeTasks
    ) {}

    public record StatisticsResponse(
            int onTimeRate,
            double avgTaskTimeDays,
            double wastagePercent,
            int totalOutputMeters,
            List<StageTargetProgress> outputAgainstTarget,
            List<PersonWorkload> workloadPerPerson
    ) {}

    public record InvoiceDto(
            Long id,
            String invoiceNumber,
            Long orderId,
            String orderName,
            Long customerUserId,
            String customerName,
            String customerContact,
            int quantityMeters,
            BigDecimal ratePerMeter,
            BigDecimal gstPercent,
            BigDecimal discountAmount,
            BigDecimal subtotalAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            LocalDate issueDate,
            LocalDate dueDate,
            LocalDate paidDate,
            String paymentMethod,
            String notes,
            InvoiceStatus status,
            String statusLabel,
            boolean overdue
    ) {}

    public record InvoiceRequest(
            Long orderId,
            String orderName,
            Long customerUserId,
            @NotBlank String customerName,
            String customerContact,
            @Min(1) int quantityMeters,
            @NotNull @DecimalMin("0.01") BigDecimal ratePerMeter,
            @NotNull @DecimalMin("0.00") BigDecimal gstPercent,
            BigDecimal discountAmount,
            @NotNull LocalDate issueDate,
            @NotNull LocalDate dueDate,
            InvoiceStatus status,
            String paymentMethod,
            String notes
    ) {}

    public record InvoiceStatusUpdateRequest(
            @NotNull InvoiceStatus status,
            String paymentMethod,
            LocalDate paidDate
    ) {}

    public record BillingSummaryDto(
            int totalInvoices,
            int paidCount,
            int pendingCount,
            int overdueCount,
            BigDecimal totalBilled,
            BigDecimal totalCollected,
            BigDecimal totalPending
    ) {}

    public record BillingListResponse(
            BillingSummaryDto summary,
            List<InvoiceDto> invoices
    ) {}
}
