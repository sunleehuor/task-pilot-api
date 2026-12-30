package com.company.taskpilot.modules.systemuser.repository;

import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SystemUserRepository extends JpaRepository<SystemUser, Long> {
  @EntityGraph(attributePaths = {"role", "role.permissions"})
  Optional<SystemUser> findByUuid(UUID uuid);

  @EntityGraph(attributePaths = "role")
  Optional<SystemUser> findWithRoleByUuid(UUID uuid);

  @Override
  @EntityGraph(attributePaths = "role")
  @NonNull Page<SystemUser> findAll(@NonNull Pageable pageable);

  Optional<SystemUser> findByUsername(String username);

  boolean existsByUsername(String username);

  boolean existsByUsernameIgnoreCase(String username);

  boolean existsByUsernameIgnoreCaseAndUuidNot(String username, UUID uuid);
}
