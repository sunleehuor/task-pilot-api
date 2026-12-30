package com.company.taskpilot.modules.auth.dto;

import com.company.taskpilot.common.annotations.validation.ValidPhoneCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for user registration")
public record AuthRegisterRequestDto(
    @Schema(description = "Phone country code (only 855 supported)", example = "855")
        @NotBlank(message = "{validation.phoneCode.required}")
        @Size(min = 1, max = 3, message = "{validation.phoneCode.size}")
        @ValidPhoneCode
        String phoneCode,
    @Schema(description = "Phone number without country code", example = "12345678")
        @NotBlank(message = "{validation.phoneNumber.required}")
        @Size(min = 6, max = 12, message = "{validation.phoneNumber.size}")
        @Pattern(regexp = "^[0-9]+$", message = "{validation.phoneNumber.digits}")
        String phoneNumber,
    @Schema(description = "User password", example = "123456")
        @NotBlank(message = "{validation.password.required}")
        @Size(min = 6, message = "{validation.password.min}")
        String password,
    @Schema(description = "User display name", example = "John Doe", nullable = true)
        @Size(min = 3, max = 50, message = "{validation.name.size}")
        String name) {}
