package com.company.taskpilot.modules.systemauth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request payload for refreshing system user JWT tokens")
public record SystemUserRefreshRequestDto(
    @Schema(description = "System user refresh token", example = "eyJhbGciOiJIUzI1NiJ9...")
        @NotBlank(message = "{validation.refreshToken.required}")
        String refreshToken) {}
