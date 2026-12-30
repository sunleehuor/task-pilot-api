package com.company.ecommerce.modules.role.repository;

import com.company.ecommerce.modules.role.entity.Role;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
  Optional<Role> findByUuid(UUID uuid);

  @EntityGraph(attributePaths = "permissions")
  Optional<Role> findWithPermissionsByUuid(UUID uuid);

  boolean existsByNameIgnoreCase(String name);

  boolean existsByNameIgnoreCaseAndUuidNot(String name, UUID uuid);
}
