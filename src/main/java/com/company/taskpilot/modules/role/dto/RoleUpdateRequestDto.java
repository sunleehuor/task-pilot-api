package com.company.taskpilot.modules.role.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for updating a role")
public record RoleUpdateRequestDto(
    @NotBlank(message = "{validation.roleName.required}")
        @Size(max = 100, message = "{validation.roleName.size}")
        @Schema(description = "Unique role name", example = "Catalog Manager")
        String name,
    @Size(max = 255, message = "{validation.roleDescription.size}")
        @Schema(
            description = "Optional role description",
            example = "Manages product catalog and inventory")
        String description) {}
