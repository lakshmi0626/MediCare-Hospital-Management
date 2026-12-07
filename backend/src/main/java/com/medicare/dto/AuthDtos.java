package com.medicare.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class AuthDtos {
    public record LoginRequest(
            @NotBlank(message = "Username or email is required") String username,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record RegisterPatientRequest(
            @NotBlank(message = "Username is required") @Size(min = 3, max = 60) String username,
            @NotBlank(message = "Email is required") @Email String email,
            @NotBlank(message = "Password is required") @Size(min = 6, max = 100) String password,
            @NotBlank(message = "Full name is required") String fullName,
            @NotBlank(message = "Phone is required") String phone,
            @NotNull(message = "Date of birth is required") LocalDate dateOfBirth,
            @NotBlank(message = "Gender is required") String gender,
            String address,
            String bloodGroup,
            String emergencyContactName,
            String emergencyContactPhone
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank(message = "Email is required") @Email String email
    ) {}

    public record ResetPasswordRequest(
            @NotBlank(message = "Token is required") String token,
            @NotBlank(message = "New password is required") @Size(min = 6, max = 100) String newPassword
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,
            @NotBlank(message = "New password is required") @Size(min = 6, max = 100) String newPassword
    ) {}

    public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required") String fullName,
            @NotBlank(message = "Email is required") @Email String email,
            String phone,
            String profilePhotoUrl
    ) {}

    public record CreateUserRequest(
            @NotBlank @Size(min = 3, max = 60) String username,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotBlank String fullName,
            String phone,
            @NotBlank String role
    ) {}

    public record UserSummaryDto(
            Long id,
            String username,
            String email,
            String fullName,
            String phone,
            String role,
            boolean active,
            String profilePhotoUrl,
            Long patientId,
            Long doctorId,
            LocalDateTime lastLoginAt,
            LocalDateTime createdAt
    ) {}

    public record AuthResponse(
            String token,
            UserSummaryDto user
    ) {}
}
