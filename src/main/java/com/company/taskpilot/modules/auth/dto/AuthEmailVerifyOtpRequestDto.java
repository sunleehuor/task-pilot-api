package com.company.taskpilot.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(description = "Request payload for verifying email registration OTP")
public record AuthEmailVerifyOtpRequestDto(
    @Schema(description = "User email address", example = "user@example.com")
        @NotBlank(message = "{validation.email.required}")
        @Email(message = "{validation.email.invalid}")
        String email,
    @Schema(description = "6-digit OTP code", example = "123456")
        @NotBlank(message = "{validation.otp.required}")
        @Pattern(regexp = "^[0-9]{6}$", message = "{validation.otp.format}")
        String otp) {}
