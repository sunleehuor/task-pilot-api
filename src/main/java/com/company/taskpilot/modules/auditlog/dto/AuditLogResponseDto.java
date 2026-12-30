package com.company.taskpilot.modules.auditlog.dto;

import com.company.taskpilot.modules.auditlog.enums.ActorType;
import com.company.taskpilot.modules.auditlog.enums.AuditAction;
import com.company.taskpilot.modules.auditlog.enums.AuditModule;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Read-only API response DTO representing a sanitized audit log entry. */
@Schema(description = "Sanitized audit log record")
public record AuditLogResponseDto(
    @Schema(description = "Audit log UUID") UUID id,
    @Schema(description = "Tenant UUID, if multi-tenant") UUID tenantId,
    @Schema(description = "Actor user UUID") UUID userId,
    @Schema(description = "Type of actor that performed the action") ActorType actorType,
    @Schema(description = "Action performed") AuditAction action,
    @Schema(description = "Business module") AuditModule module,
    @Schema(description = "Target entity type") String entityType,
    @Schema(description = "Target entity identifier") String entityId,
    @Schema(description = "Human-readable description") String description,
    @Schema(description = "Sanitized state prior to the change") Map<String, Object> oldValue,
    @Schema(description = "Sanitized state after the change") Map<String, Object> newValue,
    @Schema(description = "Client IP address") String ipAddress,
    @Schema(description = "Client User-Agent header") String userAgent,
    @Schema(description = "Correlation request ID") String requestId,
    @Schema(description = "UTC creation timestamp") Instant createdAt) {}
