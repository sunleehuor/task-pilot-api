package com.company.taskpilot.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for user email login")
public record AuthEmailLoginRequestDto(
    @Schema(description = "User email address", example = "user@example.com")
        @NotBlank(message = "{validation.email.required}")
        @Email(message = "{validation.email.invalid}")
        String email,
    @Schema(description = "User password", example = "123456")
        @NotBlank(message = "{validation.password.required}")
        @Size(min = 6, message = "{validation.password.min}")
        String password) {}
