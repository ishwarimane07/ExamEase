package com.examease.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 100)
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address")
            @Size(max = 150)
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 72, message = "Password must be 6-72 characters")
            String password,

            @Size(max = 20) String phone,
            @Size(max = 150) String college,
            @Size(max = 100) String course
    ) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email String email,
            @NotBlank(message = "Password is required") String password
    ) {
    }

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            String phone,
            String college,
            String course,
            LocalDateTime createdAt
    ) {
    }

    public record AuthResponse(String token, String tokenType, UserResponse user) {
    }

    public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
            @Size(max = 20) String phone,
            @Size(max = 150) String college,
            @Size(max = 100) String course
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 6, max = 72, message = "New password must be 6-72 characters") String newPassword
    ) {
    }
}
