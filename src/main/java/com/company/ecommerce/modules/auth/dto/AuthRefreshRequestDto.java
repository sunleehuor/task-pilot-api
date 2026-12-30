package com.company.ecommerce.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request payload for refreshing user JWT tokens")
public record AuthRefreshRequestDto(
    @Schema(description = "User refresh token", example = "eyJhbGciOiJIUzI1NiJ9...")
        @NotBlank(message = "{validation.refreshToken.required}")
        String refreshToken) {}
