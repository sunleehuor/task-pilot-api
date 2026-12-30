package com.company.ecommerce.modules.systemuser.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Role summary assigned to a system user")
public record SystemUserRoleResponseDto(
    @Schema(
            description = "Unique role identifier",
            example = "550e8400-e29b-41d4-a716-446655440000")
        UUID uuid,
    @Schema(description = "Role name", example = "Catalog Manager") String name) {}
