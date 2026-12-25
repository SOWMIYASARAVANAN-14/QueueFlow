package com.queueflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthDtos() {
    public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
        @Size(max = 30) String phone,
        @Size(max = 100) String department
    ) {}

    public record ChangePasswordRequest(
        @NotBlank(message = "Current password is required") String currentPassword,
        @NotBlank(message = "New password is required") @Size(min = 8, max = 72, message = "New password must be 8–72 characters") String newPassword
    ) {}

    public record CreateUserRequest(
        @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
        @NotBlank(message = "Email is required") @Email(message = "Valid email required") @Size(max = 160) String email,
        @NotBlank(message = "Password is required") @Size(min = 8, max = 72) String password,
        @NotBlank(message = "Role is required") String role,
        @Size(max = 30) String phone,
        @Size(max = 100) String department
    ) {}

    public record UpdateUserRoleRequest(
        @NotBlank(message = "Role is required") String role
    ) {}

    public record UpdateUserStatusRequest(
        boolean active
    ) {}

    public record UserSummaryResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String role,
        String department,
        boolean active,
        java.time.Instant createdAt
    ) {}
}
