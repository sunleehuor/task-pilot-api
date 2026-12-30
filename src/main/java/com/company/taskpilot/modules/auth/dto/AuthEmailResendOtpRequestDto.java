package com.company.taskpilot.modules.auth.dto;

import com.company.taskpilot.modules.auth.enums.OtpPurpose;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Request payload for resending an email OTP")
public record AuthEmailResendOtpRequestDto(
    @Schema(description = "User email address", example = "user@example.com")
        @NotBlank(message = "{validation.email.required}")
        @Email(message = "{validation.email.invalid}")
        String email,
    @Schema(description = "OTP purpose", example = "REGISTER")
        @NotNull(message = "{validation.otpPurpose.required}")
        OtpPurpose purpose) {}
