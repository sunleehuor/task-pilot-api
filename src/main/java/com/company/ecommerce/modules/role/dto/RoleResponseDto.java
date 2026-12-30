package com.company.ecommerce.modules.role.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Role response payload")
public record RoleResponseDto(
    @Schema(
            description = "Unique role identifier",
            example = "550e8400-e29b-41d4-a716-446655440000")
        UUID uuid,
    @Schema(description = "Role name", example = "Catalog Manager") String name,
    @Schema(description = "Role description", example = "Manages product catalog and inventory")
        String description,
    @Schema(description = "Permissions assigned to this role")
        List<PermissionResponseDto> permissions,
    @Schema(description = "Creation timestamp") Instant createdAt,
    @Schema(description = "Last update timestamp") Instant updatedAt) {}
