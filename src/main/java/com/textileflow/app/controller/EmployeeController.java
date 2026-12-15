package com.textileflow.app.controller;

import com.textileflow.app.domain.UserAccount;
import com.textileflow.app.domain.enums.EmployeeStatus;
import com.textileflow.app.domain.enums.UserRole;
import com.textileflow.app.dto.PortalDtos.*;
import com.textileflow.app.repository.*;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final UserAccountRepository userRepo;
    private final ProductionTaskRepository taskRepo;
    private final StageOutputLogRepository outputLogRepo;
    private final ChatMessageRepository chatMessageRepo;
    private final AppNotificationRepository notificationRepo;
    private final BillingInvoiceRepository invoiceRepo;
    private final PasswordEncoder passwordEncoder;

    public EmployeeController(
            UserAccountRepository userRepo,
            ProductionTaskRepository taskRepo,
            StageOutputLogRepository outputLogRepo,
            ChatMessageRepository chatMessageRepo,
            AppNotificationRepository notificationRepo,
            BillingInvoiceRepository invoiceRepo,
            PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.taskRepo = taskRepo;
        this.outputLogRepo = outputLogRepo;
        this.chatMessageRepo = chatMessageRepo;
        this.notificationRepo = notificationRepo;
        this.invoiceRepo = invoiceRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public List<EmployeeDto> list(@RequestParam(required = false) UserRole role) {
        List<UserAccount> users = role == null
                ? userRepo.findByRoleNotOrderByNameAsc(UserRole.ADMIN)
                : userRepo.findByRoleOrderByNameAsc(role);
        return users.stream().map(this::toDto).toList();
    }

    @PostMapping
    public EmployeeDto create(@Valid @RequestBody EmployeeRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepo.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Email already registered");
        }
        UserAccount u = new UserAccount();
        u.setName(req.name().trim());
        u.setEmail(email);
        u.setPhone(req.phone() != null ? req.phone().trim() : "");
        u.setRole(req.role());
        u.setStatus(req.status() != null ? req.status() : EmployeeStatus.ACTIVE);
        String rawPwd = (req.password() != null && !req.password().isBlank()) ? req.password() : "password123";
        u.setPasswordHash(passwordEncoder.encode(rawPwd));
        return toDto(userRepo.save(u));
    }

    @PutMapping("/{id}")
    public EmployeeDto update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest req) {
        UserAccount u = userRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found"));
        String email = req.email().trim().toLowerCase();
        if (!u.getEmail().equalsIgnoreCase(email) && userRepo.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Email already registered");
        }
        u.setName(req.name().trim());
        u.setEmail(email);
        if (req.phone() != null) u.setPhone(req.phone().trim());
        u.setRole(req.role());
        if (req.status() != null) u.setStatus(req.status());
        if (req.password() != null && !req.password().isBlank()) {
            u.setPasswordHash(passwordEncoder.encode(req.password()));
        }
        return toDto(userRepo.save(u));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public void delete(@PathVariable Long id) {
        UserAccount u = userRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found"));
        if (u.getRole().isAdmin()) {
            throw new IllegalArgumentException("Cannot delete admin account");
        }
        // Detach foreign key references before deleting user to preserve history cleanly in MySQL
        taskRepo.clearAssignee(id);
        outputLogRepo.clearEmployee(id);
        chatMessageRepo.clearSender(id);
        notificationRepo.clearActor(id);
        invoiceRepo.clearCustomerUser(id);
        userRepo.delete(u);
    }

    private EmployeeDto toDto(UserAccount u) {
        long taskCount = taskRepo.countByAssigneeId(u.getId());
        return new EmployeeDto(
                u.getId(), u.getName(), u.getEmail(), u.getPhone(),
                u.getRole(), u.getRole().getLabel(), taskCount,
                u.getStatus(), u.getStatus().getLabel()
        );
    }
}
