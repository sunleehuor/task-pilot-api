package com.company.ecommerce.modules.role.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Permission response payload")
public record PermissionResponseDto(
    @Schema(
            description = "Unique permission identifier",
            example = "550e8400-e29b-41d4-a716-446655440000")
        UUID uuid,
    @Schema(description = "Resource or module name", example = "User") String resource,
    @Schema(description = "Action key", example = "READ") String action,
    @Schema(description = "Creation timestamp") Instant createdAt,
    @Schema(description = "Last update timestamp") Instant updatedAt) {}
