package com.textileflow.app.controller;

import com.textileflow.app.domain.ProductionTask;
import com.textileflow.app.domain.UserAccount;
import com.textileflow.app.dto.PortalDtos.*;
import com.textileflow.app.repository.ProductionTaskRepository;
import com.textileflow.app.repository.UserAccountRepository;
import com.textileflow.app.service.AnalyticsService;
import com.textileflow.app.service.CurrentUserService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final AnalyticsService analyticsService;
    private final CurrentUserService currentUserService;
    private final ProductionTaskRepository taskRepo;
    private final UserAccountRepository userRepo;

    public DashboardController(
            AnalyticsService analyticsService,
            CurrentUserService currentUserService,
            ProductionTaskRepository taskRepo,
            UserAccountRepository userRepo) {
        this.analyticsService = analyticsService;
        this.currentUserService = currentUserService;
        this.taskRepo = taskRepo;
        this.userRepo = userRepo;
    }

    @GetMapping("/dashboard")
    public DashboardResponse getDashboard(
            @RequestParam(defaultValue = "MONTHLY") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate customDate,
            @RequestParam(required = false) Long employeeId) {
        UserAccount viewer = currentUserService.requireCurrentUser();
        Long scopedEmployeeId = viewer.getRole().isAdmin() ? employeeId : viewer.getId();
        return analyticsService.buildDashboard(period, customDate, scopedEmployeeId, viewer);
    }

    @GetMapping("/statistics")
    public StatisticsResponse getStatistics(@RequestParam(defaultValue = "MONTHLY") String range) {
        return analyticsService.buildStatistics(range);
    }

    @GetMapping("/calendar")
    public List<CalendarEventDto> getCalendarEvents(@RequestParam int year, @RequestParam int month) {
        UserAccount viewer = currentUserService.requireCurrentUser();
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

        List<ProductionTask> tasks = viewer.getRole().isAdmin()
                ? taskRepo.findAllWithOrderAndAssignee()
                : taskRepo.findByAssigneeIdWithOrder(viewer.getId());

        return tasks.stream()
                .filter(t -> !t.getDueDate().isBefore(start) && !t.getDueDate().isAfter(end))
                .map(t -> new CalendarEventDto(
                        t.getId(), t.getOrder().getId(),
                        t.getStage().getLabel() + " due", t.getOrder().getName(),
                        t.getAssignee() != null ? t.getAssignee().getName() : "Unassigned",
                        t.getStage(), t.getStage().getLabel(), t.getDueDate(),
                        t.getStatus(), t.getStatus().getLabel()
                ))
                .toList();
    }

    @GetMapping("/employees/brief")
    public List<EmployeeDto> listEmployeeFilterOptions() {
        return userRepo.findAll().stream()
                .filter(u -> !u.getRole().isAdmin())
                .map(u -> new EmployeeDto(
                        u.getId(), u.getName(), u.getEmail(), u.getPhone(),
                        u.getRole(), u.getRole().getLabel(), 0L, u.getStatus(), u.getStatus().getLabel()
                ))
                .toList();
    }
}
