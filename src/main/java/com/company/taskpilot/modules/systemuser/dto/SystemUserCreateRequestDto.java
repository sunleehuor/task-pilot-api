package com.company.taskpilot.modules.systemuser.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

@Schema(description = "Request payload for creating a system user")
public record SystemUserCreateRequestDto(
    @NotBlank(message = "{validation.username.required}")
        @Size(min = 3, max = 30, message = "{validation.username.size}")
        @Schema(description = "Unique username", example = "manager01")
        String username,
    @NotBlank(message = "{validation.password.required}")
        @Size(min = 6, message = "{validation.password.min}")
        @Schema(description = "Account password (min 6 characters)", example = "secret123")
        String password,
    @NotNull(message = "{validation.roleUuid.required}")
        @Schema(
            description = "UUID of the role to assign to this system user",
            example = "550e8400-e29b-41d4-a716-446655440000")
        UUID roleUuid) {}
