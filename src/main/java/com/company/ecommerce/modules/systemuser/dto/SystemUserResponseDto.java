package com.company.ecommerce.modules.systemuser.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "System user response payload")
public record SystemUserResponseDto(
    @Schema(
            description = "Unique system user identifier",
            example = "550e8400-e29b-41d4-a716-446655440000")
        UUID uuid,
    @Schema(description = "Unique username", example = "manager01") String username,
    @Schema(description = "Whether the system user account is enabled", example = "true")
        boolean enabled,
    @Schema(description = "Whether the system user is a super admin", example = "false")
        boolean isAdmin,
    @Schema(description = "Assigned role, or null if none") SystemUserRoleResponseDto role,
    @Schema(description = "Creation timestamp") Instant createdAt,
    @Schema(description = "Last update timestamp") Instant updatedAt) {}
