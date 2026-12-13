package com.textileflow.app.controller;

import com.textileflow.app.domain.AppNotification;
import com.textileflow.app.domain.UserAccount;
import com.textileflow.app.domain.enums.NotificationType;
import com.textileflow.app.dto.AuthDtos.UserProfileDto;
import com.textileflow.app.dto.PortalDtos.*;
import com.textileflow.app.repository.AppNotificationRepository;
import com.textileflow.app.repository.UserAccountRepository;
import com.textileflow.app.service.AnalyticsService;
import com.textileflow.app.service.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class NotificationAndSettingsController {

    private final AppNotificationRepository notificationRepo;
    private final AnalyticsService analyticsService;
    private final CurrentUserService currentUserService;
    private final UserAccountRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    public NotificationAndSettingsController(
            AppNotificationRepository notificationRepo,
            AnalyticsService analyticsService,
            CurrentUserService currentUserService,
            UserAccountRepository userRepo,
            PasswordEncoder passwordEncoder) {
        this.notificationRepo = notificationRepo;
        this.analyticsService = analyticsService;
        this.currentUserService = currentUserService;
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/notifications")
    public List<NotificationDto> listNotifications(@RequestParam(required = false) String filter) {
        List<AppNotification> all = notificationRepo.findAllWithActorOrderByCreatedAtDesc();
        return all.stream()
                .filter(n -> {
                    if (filter == null || filter.equalsIgnoreCase("ALL")) return true;
                    if (filter.equalsIgnoreCase("UPDATES")) {
                        return n.getType() == NotificationType.UPDATE || n.getType() == NotificationType.TASK_DONE;
                    }
                    return n.getType().name().equalsIgnoreCase(filter);
                })
                .map(analyticsService::toNotificationDto)
                .toList();
    }

    @GetMapping("/notifications/unread-count")
    public Map<String, Long> unreadCount() {
        return Map.of("count", notificationRepo.countByReadFlagFalse());
    }

    @PostMapping("/notifications/read-all")
    public void markAllRead() {
        List<AppNotification> all = notificationRepo.findAll();
        all.forEach(n -> n.setReadFlag(true));
        notificationRepo.saveAll(all);
    }

    @PutMapping("/settings/profile")
    public UserProfileDto updateProfile(@Valid @RequestBody UpdateProfileRequest req) {
        UserAccount user = currentUserService.requireCurrentUser();
        String nextEmail = req.email().trim().toLowerCase();
        if (!user.getEmail().equalsIgnoreCase(nextEmail) && userRepo.existsByEmailIgnoreCase(nextEmail)) {
            throw new IllegalArgumentException("Email already in use");
        }
        user.setName(req.name().trim());
        user.setEmail(nextEmail);
        user.setPhone(req.phone() != null ? req.phone().trim() : "");
        return AuthController.toProfile(userRepo.save(user));
    }

    @PutMapping("/settings/password")
    public Map<String, String> updatePassword(@Valid @RequestBody UpdatePasswordRequest req) {
        UserAccount user = currentUserService.requireCurrentUser();
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepo.save(user);
        return Map.of("message", "Password updated successfully");
    }

    @PutMapping("/settings/preferences")
    public UserProfileDto updatePreferences(@RequestBody UpdatePreferencesRequest req) {
        UserAccount user = currentUserService.requireCurrentUser();
        user.setAlertOverdueTasks(req.alertOverdueTasks());
        user.setAlertShortages(req.alertShortages());
        user.setSendDailySummary(req.sendDailySummary());
        if (req.productionGoalTarget() != null && req.productionGoalTarget() >= 100) {
            user.setProductionGoalTarget(req.productionGoalTarget());
        }
        return AuthController.toProfile(userRepo.save(user));
    }
}
