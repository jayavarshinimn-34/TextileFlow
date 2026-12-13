package com.textileflow.app.controller;

import com.textileflow.app.domain.UserAccount;
import com.textileflow.app.domain.enums.ProductionStage;
import com.textileflow.app.dto.PortalDtos.*;
import com.textileflow.app.service.CurrentUserService;
import com.textileflow.app.service.PipelineService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class TaskController {

    private final PipelineService pipelineService;
    private final CurrentUserService currentUserService;

    public TaskController(PipelineService pipelineService, CurrentUserService currentUserService) {
        this.pipelineService = pipelineService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/tasks")
    public List<TaskDto> listTasks(@RequestParam(required = false) ProductionStage stage) {
        return pipelineService.listTasks(stage);
    }

    @PostMapping("/tasks")
    @PreAuthorize("hasRole('ADMIN')")
    public TaskDto assignTask(@Valid @RequestBody AssignTaskRequest req) {
        return pipelineService.assignTask(req);
    }

    @PutMapping("/tasks/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TaskDto updateTask(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Long assigneeId = body.get("assigneeId") != null && !body.get("assigneeId").toString().isBlank()
                ? Long.valueOf(body.get("assigneeId").toString())
                : null;
        LocalDate dueDate = body.get("dueDate") != null && !body.get("dueDate").toString().isBlank()
                ? LocalDate.parse(body.get("dueDate").toString())
                : null;
        Integer targetMeters = body.get("targetMeters") != null
                ? Integer.valueOf(body.get("targetMeters").toString())
                : null;
        return pipelineService.reassignOrUpdateTask(id, assigneeId, dueDate, targetMeters);
    }

    @DeleteMapping("/tasks/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteTask(@PathVariable Long id) {
        pipelineService.deleteTask(id);
    }

    @GetMapping("/my-tasks")
    public List<TaskDto> myTasks() {
        UserAccount user = currentUserService.requireCurrentUser();
        return pipelineService.listTasksForUser(user.getId());
    }

    @PutMapping("/my-tasks/{id}/progress")
    public TaskDto updateProgress(@PathVariable Long id, @Valid @RequestBody UpdateTaskProgressRequest req) {
        UserAccount user = currentUserService.requireCurrentUser();
        return pipelineService.updateTaskProgress(id, req, user);
    }
}
