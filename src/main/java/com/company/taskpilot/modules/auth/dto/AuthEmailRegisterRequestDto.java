package com.company.taskpilot.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for user email registration")
public record AuthEmailRegisterRequestDto(
    @Schema(description = "User email address", example = "user@example.com")
        @NotBlank(message = "{validation.email.required}")
        @Email(message = "{validation.email.invalid}")
        @Size(max = 255, message = "{validation.email.size}")
        String email,
    @Schema(description = "User password", example = "123456")
        @NotBlank(message = "{validation.password.required}")
        @Size(min = 6, message = "{validation.password.min}")
        String password,
    @Schema(description = "User display name", example = "John Doe", nullable = true)
        @Size(min = 3, max = 50, message = "{validation.name.size}")
        String name) {}
