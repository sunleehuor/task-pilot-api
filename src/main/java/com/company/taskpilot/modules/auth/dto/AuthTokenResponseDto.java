package com.company.taskpilot.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "JWT tokens returned after successful authentication")
public record AuthTokenResponseDto(
    @Schema(description = "JWT access token") String accessToken,
    @Schema(description = "JWT refresh token") String refreshToken,
    @Schema(description = "Refresh token expiration in milliseconds", example = "604800000")
        long expiredIn) {}
