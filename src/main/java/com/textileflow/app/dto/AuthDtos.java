package com.textileflow.app.dto;

import com.textileflow.app.domain.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record SignupRequest(
            @NotBlank @Size(min = 2, max = 120) String name,
            @NotBlank @Email String email,
            @NotBlank String phone,
            UserRole role,
            @NotBlank @Size(min = 6, max = 100) String password
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String newPassword
    ) {}

    public record UserProfileDto(
            Long id,
            String name,
            String email,
            String phone,
            UserRole role,
            String roleLabel,
            boolean admin,
            boolean alertOverdueTasks,
            boolean alertShortages,
            boolean sendDailySummary,
            int productionGoalTarget
    ) {}
}
