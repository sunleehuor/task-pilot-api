package com.company.taskpilot.modules.systemauth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(description = "Response payload representing the authenticated system user profile")
public record SystemUserProfileResponseDto(
    @Schema(description = "Public system user UUID") UUID uuid,
    @Schema(description = "System user username", example = "superadmin") String username,
    @Schema(description = "Whether the system user account is enabled", example = "true")
        boolean enabled,
    @Schema(description = "Whether the system user is a super admin", example = "true")
        boolean isAdmin,
    @Schema(
            description = "List of permission keys granted to the system user",
            example = "[\"User:READ\", \"Role:WRITE\"]")
        List<String> permissions) {}
