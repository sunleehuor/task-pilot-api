package com.company.taskpilot.modules.user.repository;

import com.company.taskpilot.modules.user.entity.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
  Optional<User> findByUuid(UUID uuid);

  Optional<User> findByPhoneCodeAndPhoneNumber(String phoneCode, String phoneNumber);

  boolean existsByPhoneCodeAndPhoneNumber(String phoneCode, String phoneNumber);

  boolean existsByPhoneCodeAndPhoneNumberAndUuidNot(
      String phoneCode, String phoneNumber, UUID uuid);
}
