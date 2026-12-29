package com.ashkan.ticketing.auth.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(min = 8, max = 72) String password) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record LogoutRequest(String refreshToken) {}
    public record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank @Size(min=10,max=72) String newPassword) {}
    public record ForgotPasswordRequest(@NotBlank @Email @Size(max=190) String email) {}
    public record ResetPasswordRequest(@NotBlank String token, @NotBlank @Size(min=10,max=72) String newPassword) {}
    public record SecurityEventDto(String eventType,String ipAddress,String userAgent,String details,java.time.Instant createdAt) {}

    public record UserDto(String id, String fullName, String email, String role) {}

    public record TokenResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresIn,
            UserDto user) {}
}
