package com.company.taskpilot.modules.auditlog.dto;

import com.company.taskpilot.modules.auditlog.enums.AuditAction;
import com.company.taskpilot.modules.auditlog.enums.AuditModule;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Query filter criteria for searching paginated audit logs. */
@Schema(description = "Filter parameters for querying audit logs")
public record AuditLogFilterRequest(
    @Schema(description = "Filter by actor user UUID") UUID userId,
    @Schema(description = "Filter by tenant UUID") UUID tenantId,
    @Schema(description = "Filter by audit action") AuditAction action,
    @Schema(description = "Filter by business module") AuditModule module,
    @Schema(description = "Filter by entity type", example = "ROLE")
        @Size(max = 100, message = "Entity type must not exceed 100 characters")
        String entityType,
    @Schema(description = "Filter by entity identifier")
        @Size(max = 128, message = "Entity ID must not exceed 128 characters")
        String entityId,
    @Schema(description = "Filter records created on or after this UTC timestamp")
        Instant startDate,
    @Schema(description = "Filter records created on or before this UTC timestamp")
        Instant endDate) {}
