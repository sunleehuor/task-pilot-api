package com.company.taskpilot.modules.auditlog.mapper;

import com.company.taskpilot.modules.auditlog.dto.AuditLogResponseDto;
import com.company.taskpilot.modules.auditlog.entity.AuditLog;
import org.springframework.stereotype.Component;

/** Maps {@link AuditLog} entities to read-only {@link AuditLogResponseDto} records. */
@Component
public class AuditLogMapper {

  public AuditLogResponseDto toResponseDto(AuditLog entity) {
    if (entity == null) {
      return null;
    }

    return new AuditLogResponseDto(
        entity.getId(),
        entity.getTenantId(),
        entity.getUserId(),
        entity.getActorType(),
        entity.getAction(),
        entity.getModule(),
        entity.getEntityType(),
        entity.getEntityId(),
        entity.getDescription(),
        entity.getOldValue(),
        entity.getNewValue(),
        entity.getIpAddress(),
        entity.getUserAgent(),
        entity.getRequestId(),
        entity.getCreatedAt());
  }
}
