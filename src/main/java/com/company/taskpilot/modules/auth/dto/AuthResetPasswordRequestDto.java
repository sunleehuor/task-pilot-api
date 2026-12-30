package com.company.taskpilot.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for resetting password with email OTP")
public record AuthResetPasswordRequestDto(
    @Schema(description = "User email address", example = "user@example.com")
        @NotBlank(message = "{validation.email.required}")
        @Email(message = "{validation.email.invalid}")
        String email,
    @Schema(description = "6-digit OTP code", example = "123456")
        @NotBlank(message = "{validation.otp.required}")
        @Pattern(regexp = "^[0-9]{6}$", message = "{validation.otp.format}")
        String otp,
    @Schema(description = "New user password", example = "newpass123")
        @NotBlank(message = "{validation.password.required}")
        @Size(min = 6, message = "{validation.password.min}")
        String newPassword) {}
