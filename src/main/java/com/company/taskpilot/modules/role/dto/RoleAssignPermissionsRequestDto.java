package com.company.taskpilot.modules.role.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

@Schema(description = "Request payload for replacing permissions assigned to a role")
public record RoleAssignPermissionsRequestDto(
    @NotNull(message = "{validation.permissionUuids.required}")
        @Schema(
            description = "List of permission UUIDs to assign to the role",
            example = "[\"550e8400-e29b-41d4-a716-446655440000\"]")
        List<@NotNull(message = "{validation.permissionUuid.required}") UUID> permissionUuids) {}
