package com.company.ecommerce.modules.role.repository;

import com.company.ecommerce.modules.role.entity.Permission;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, Long> {
  Optional<Permission> findByUuid(UUID uuid);

  Optional<Permission> findByResourceAndAction(String resource, String action);

  List<Permission> findAllByUuidIn(Collection<UUID> uuids);
}
