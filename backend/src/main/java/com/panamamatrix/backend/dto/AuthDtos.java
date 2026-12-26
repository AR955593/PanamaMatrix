package com.panamamatrix.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    public static class RegisterRequest {
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120, message = "Full name must be 2 to 120 characters")
        public String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        public String email;

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        public String password;

        @Size(min = 3, max = 3, message = "Currency code must be 3-letter ISO 4217")
        public String preferredCurrency = "USD";
    }

    public static class LoginRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        public String email;

        @NotBlank(message = "Password is required")
        public String password;
    }

    public static class RefreshRequest {
        @NotBlank(message = "Refresh token is required")
        public String refreshToken;
    }

    public static class UpdateProfileRequest {
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120, message = "Full name must be 2 to 120 characters")
        public String fullName;

        @Size(min = 3, max = 3, message = "Currency code must be 3-letter ISO 4217")
        public String preferredCurrency;

        public Boolean indianGrouping;
    }

    public static class ChangePasswordRequest {
        @NotBlank(message = "Current password is required")
        public String currentPassword;

        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 100, message = "New password must be at least 8 characters")
        public String newPassword;
    }

    public static class PasswordResetRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        public String email;
    }

    public static class PasswordResetConfirmRequest {
        @NotBlank(message = "Reset token is required")
        public String resetToken;

        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 100, message = "New password must be at least 8 characters")
        public String newPassword;
    }

    public static class UserProfileResponse {
        public Long id;
        public String fullName;
        public String email;
        public String role;
        public String preferredCurrency;
        public boolean indianGrouping;

        public UserProfileResponse(
                Long id, String fullName, String email, String role,
                String preferredCurrency, boolean indianGrouping) {
            this.id = id;
            this.fullName = fullName;
            this.email = email;
            this.role = role;
            this.preferredCurrency = preferredCurrency;
            this.indianGrouping = indianGrouping;
        }
    }

    public static class AuthResponse {
        public String accessToken;
        public String refreshToken;
        public long expiresInMs;
        public UserProfileResponse user;

        public AuthResponse(String accessToken, String refreshToken, long expiresInMs, UserProfileResponse user) {
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.expiresInMs = expiresInMs;
            this.user = user;
        }
    }

    public static class PasswordResetRequestResponse {
        public String message;
        public boolean emailDeliveryConfigured;
        public String devResetToken; // Only populated when mail is unconfigured in local dev/test
    }
}
