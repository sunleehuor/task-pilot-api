package com.company.ecommerce.modules.auditlog.repository;

import com.company.ecommerce.modules.auditlog.entity.AuditLog;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/**
 * Append-only repository for querying and persisting {@link AuditLog} records.
 *
 * <p>Update and delete operations must never be exposed or invoked.
 */
@Repository
public interface AuditLogRepository
    extends JpaRepository<AuditLog, UUID>, JpaSpecificationExecutor<AuditLog> {

  Page<AuditLog> findByEntityTypeAndEntityId(String entityType, String entityId, Pageable pageable);

  Page<AuditLog> findByTenantIdAndEntityTypeAndEntityId(
      UUID tenantId, String entityType, String entityId, Pageable pageable);
}
