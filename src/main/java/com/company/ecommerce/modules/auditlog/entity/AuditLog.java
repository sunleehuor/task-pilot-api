package com.company.ecommerce.modules.auditlog.entity;

import com.company.ecommerce.modules.auditlog.enums.ActorType;
import com.company.ecommerce.modules.auditlog.enums.AuditAction;
import com.company.ecommerce.modules.auditlog.enums.AuditModule;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Append-only JPA entity representing an end-user or administrative business audit record.
 *
 * <p>Marked {@link Immutable} at the Hibernate level and protected by a PostgreSQL trigger at the
 * database level to prevent updates or deletions.
 */
@Getter
@Setter
@Entity
@Immutable
@Table(name = "audit_logs")
public class AuditLog {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(name = "id", nullable = false, updatable = false)
  private UUID id;

  @Column(name = "tenant_id", updatable = false)
  private UUID tenantId;

  @Column(name = "user_id", updatable = false)
  private UUID userId;

  @Enumerated(EnumType.STRING)
  @Column(name = "actor_type", nullable = false, length = 32, updatable = false)
  private ActorType actorType;

  @Enumerated(EnumType.STRING)
  @Column(name = "action", nullable = false, length = 64, updatable = false)
  private AuditAction action;

  @Enumerated(EnumType.STRING)
  @Column(name = "module", nullable = false, length = 64, updatable = false)
  private AuditModule module;

  @Column(name = "entity_type", length = 100, updatable = false)
  private String entityType;

  @Column(name = "entity_id", length = 128, updatable = false)
  private String entityId;

  @Column(name = "description", columnDefinition = "TEXT", updatable = false)
  private String description;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "old_value", columnDefinition = "jsonb", updatable = false)
  private Map<String, Object> oldValue;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "new_value", columnDefinition = "jsonb", updatable = false)
  private Map<String, Object> newValue;

  @Column(name = "ip_address", length = 64, updatable = false)
  private String ipAddress;

  @Column(name = "user_agent", length = 512, updatable = false)
  private String userAgent;

  @Column(name = "request_id", length = 128, updatable = false)
  private String requestId;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @PrePersist
  protected void onPrePersist() {
    if (this.createdAt == null) {
      this.createdAt = Instant.now();
    }
  }
}
