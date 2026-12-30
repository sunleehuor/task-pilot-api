package com.company.taskpilot.modules.auditlog.service;

import com.company.taskpilot.common.exceptions.BusinessException;
import com.company.taskpilot.common.exceptions.ResourceNotFoundException;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.logging.SensitiveDataMasker;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auditlog.dto.AuditEvent;
import com.company.taskpilot.modules.auditlog.dto.AuditLogFilterRequest;
import com.company.taskpilot.modules.auditlog.dto.AuditLogResponseDto;
import com.company.taskpilot.modules.auditlog.entity.AuditLog;
import com.company.taskpilot.modules.auditlog.enums.ActorType;
import com.company.taskpilot.modules.auditlog.mapper.AuditLogMapper;
import com.company.taskpilot.modules.auditlog.repository.AuditLogRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Append-only service for recording and querying sanitized business audit logs.
 *
 * <p>Uses a thread-local re-entrancy guard to prevent recursive audit logging, sanitizes all
 * payloads before persistence, and enforces UTC timestamps.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogService {

  private static final ThreadLocal<Boolean> LOGGING_IN_PROGRESS =
      ThreadLocal.withInitial(() -> Boolean.FALSE);

  private final AuditLogRepository auditLogRepository;
  private final AuditLogMapper auditLogMapper;
  private final AuditContextResolver auditContextResolver;
  private final SensitiveDataMasker sensitiveDataMasker;
  private final MessageService messageService;

  /**
   * Records an audit event in the current transaction (when {@code critical = true}) after
   * sanitizing sensitive fields and resolving trusted server-side actor/request context.
   */
  @Transactional(propagation = Propagation.REQUIRED)
  public void log(AuditEvent event) {
    if (event == null || event.getAction() == null || event.getModule() == null) {
      throw new IllegalArgumentException("AuditEvent, action, and module must not be null");
    }

    if (Boolean.TRUE.equals(LOGGING_IN_PROGRESS.get())) {
      return;
    }

    LOGGING_IN_PROGRESS.set(Boolean.TRUE);
    try {
      AuditLog auditLog = buildAuditLog(event);
      auditLogRepository.save(auditLog);
    } catch (RuntimeException ex) {
      log.error(
          "Failed to persist audit log for action={} module={}: {}",
          event.getAction(),
          event.getModule(),
          sensitiveDataMasker.sanitizeForLog(ex.getMessage()));
      if (event.isCritical()) {
        throw ex;
      }
    } finally {
      LOGGING_IN_PROGRESS.remove();
    }
  }

  /**
   * Records a non-critical security/auth failure event in an independent transaction so the audit
   * record is preserved even when the caller throws an authentication or access-denied exception.
   *
   * <p><strong>Connection pool note:</strong> Callers must not invoke this method from inside an
   * active {@code @Transactional} boundary, because {@code REQUIRES_NEW} suspends the outer
   * transaction (retaining its connection) while acquiring a second connection from HikariCP, which
   * can exhaust or deadlock the pool under concurrency.
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void logIndependent(AuditEvent event) {
    if (event == null || event.getAction() == null || event.getModule() == null) {
      return;
    }

    if (Boolean.TRUE.equals(LOGGING_IN_PROGRESS.get())) {
      return;
    }

    LOGGING_IN_PROGRESS.set(Boolean.TRUE);
    try {
      AuditLog auditLog = buildAuditLog(event);
      auditLogRepository.save(auditLog);
    } catch (RuntimeException ex) {
      log.error(
          "Failed to persist independent audit log for action={} module={}: {}",
          event.getAction(),
          event.getModule(),
          sensitiveDataMasker.sanitizeForLog(ex.getMessage()));
      if (event.isCritical()) {
        throw ex;
      }
    } finally {
      LOGGING_IN_PROGRESS.remove();
    }
  }

  @Transactional(readOnly = true)
  public ApiResponse<List<AuditLogResponseDto>> listAuditLogs(
      AuditLogFilterRequest filter, Pageable pageable) {
    if (filter != null
        && filter.startDate() != null
        && filter.endDate() != null
        && filter.startDate().isAfter(filter.endDate())) {
      throw new BusinessException("auditLog.invalidDateRange");
    }

    Specification<AuditLog> spec = buildSpecification(filter);
    Page<AuditLogResponseDto> page =
        auditLogRepository.findAll(spec, pageable).map(auditLogMapper::toResponseDto);
    return ApiResponse.fromPage(messageService.get("auditLog.listed"), page);
  }

  @Transactional(readOnly = true)
  public ApiResponse<AuditLogResponseDto> getAuditLogById(UUID id) {
    AuditLog auditLog =
        auditLogRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("auditLog.notFound"));
    return ApiResponse.ok(
        messageService.get("auditLog.fetched"), auditLogMapper.toResponseDto(auditLog));
  }

  @Transactional(readOnly = true)
  public ApiResponse<List<AuditLogResponseDto>> getAuditLogsByEntity(
      String entityType, String entityId, UUID tenantId, Pageable pageable) {
    Page<AuditLog> page =
        tenantId != null
            ? auditLogRepository.findByTenantIdAndEntityTypeAndEntityId(
                tenantId, entityType.trim(), entityId.trim(), pageable)
            : auditLogRepository.findByEntityTypeAndEntityId(
                entityType.trim(), entityId.trim(), pageable);

    return ApiResponse.fromPage(
        messageService.get("auditLog.listed"), page.map(auditLogMapper::toResponseDto));
  }

  private AuditLog buildAuditLog(AuditEvent event) {
    AuditContextResolver.ResolvedActor resolvedActor = auditContextResolver.resolveActor();
    AuditContextResolver.RequestMetadata requestMetadata =
        auditContextResolver.resolveRequestMetadata();

    // Never trust client-supplied user IDs when an authenticated SecurityContext exists;
    // allow explicit userId/actorType only for unauthenticated flows (e.g. login/register) or
    // explicit SYSTEM/SERVICE background actors.
    UUID userId = resolvedActor.userId() != null ? resolvedActor.userId() : event.getUserId();
    ActorType actorType =
        resolvedActor.actorType() != ActorType.ANONYMOUS
            ? resolvedActor.actorType()
            : (event.getActorType() != null ? event.getActorType() : ActorType.ANONYMOUS);

    Map<String, Object> sanitizedOld = sensitiveDataMasker.sanitizeToMap(event.getOldValue());
    Map<String, Object> sanitizedNew = sensitiveDataMasker.sanitizeToMap(event.getNewValue());

    AuditLog auditLog = new AuditLog();
    auditLog.setTenantId(event.getTenantId());
    auditLog.setUserId(userId);
    auditLog.setActorType(actorType);
    auditLog.setAction(event.getAction());
    auditLog.setModule(event.getModule());
    auditLog.setEntityType(truncate(sanitizeText(event.getEntityType()), 100));
    auditLog.setEntityId(truncate(sanitizeText(event.getEntityId()), 128));
    auditLog.setDescription(sanitizeText(event.getDescription()));
    auditLog.setOldValue(sanitizedOld);
    auditLog.setNewValue(sanitizedNew);
    auditLog.setIpAddress(requestMetadata.ipAddress());
    auditLog.setUserAgent(requestMetadata.userAgent());
    auditLog.setRequestId(requestMetadata.requestId());
    auditLog.setCreatedAt(Instant.now());
    return auditLog;
  }

  private Specification<AuditLog> buildSpecification(AuditLogFilterRequest filter) {
    return (root, query, cb) -> {
      if (filter == null) {
        return cb.conjunction();
      }
      List<Predicate> predicates = new ArrayList<>();
      if (filter.userId() != null) {
        predicates.add(cb.equal(root.get("userId"), filter.userId()));
      }
      if (filter.tenantId() != null) {
        predicates.add(cb.equal(root.get("tenantId"), filter.tenantId()));
      }
      if (filter.action() != null) {
        predicates.add(cb.equal(root.get("action"), filter.action()));
      }
      if (filter.module() != null) {
        predicates.add(cb.equal(root.get("module"), filter.module()));
      }
      if (filter.entityType() != null && !filter.entityType().isBlank()) {
        predicates.add(cb.equal(root.get("entityType"), filter.entityType().trim()));
      }
      if (filter.entityId() != null && !filter.entityId().isBlank()) {
        predicates.add(cb.equal(root.get("entityId"), filter.entityId().trim()));
      }
      if (filter.startDate() != null) {
        predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.startDate()));
      }
      if (filter.endDate() != null) {
        predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), filter.endDate()));
      }
      return cb.and(predicates.toArray(Predicate[]::new));
    };
  }

  private String sanitizeText(String text) {
    return text == null ? null : sensitiveDataMasker.sanitizeForLog(text);
  }

  private static String truncate(String value, int maxLength) {
    if (value == null || value.length() <= maxLength) {
      return value;
    }
    return value.substring(0, maxLength);
  }
}
