package com.company.ecommerce.modules.auditlog.dto;

import com.company.ecommerce.modules.auditlog.enums.ActorType;
import com.company.ecommerce.modules.auditlog.enums.AuditAction;
import com.company.ecommerce.modules.auditlog.enums.AuditModule;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable event payload passed to {@code AuditLogService.log(AuditEvent)} by business modules.
 *
 * <p>Authenticated actor identity, IP address, user agent, request ID, and timestamp are resolved
 * server-side and never trusted from client input.
 */
@Getter
@Builder
public class AuditEvent {

  private final UUID tenantId;
  private final UUID userId;
  private final ActorType actorType;
  private final AuditAction action;
  private final AuditModule module;
  private final String entityType;
  private final String entityId;
  private final String description;
  private final Object oldValue;
  private final Object newValue;

  /**
   * When {@code true} (default), persistence failures propagate and roll back the surrounding
   * transaction. When {@code false}, failures are logged as errors without aborting the caller.
   */
  @Builder.Default private final boolean critical = true;
}
