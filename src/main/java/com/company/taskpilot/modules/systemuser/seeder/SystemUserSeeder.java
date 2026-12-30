package com.company.taskpilot.modules.systemuser.seeder;

import com.company.taskpilot.common.libs.HashService;
import com.company.taskpilot.common.seeds.Seeder;
import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import com.company.taskpilot.modules.systemuser.repository.SystemUserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Order(1)
public class SystemUserSeeder implements Seeder {

  private final SystemUserRepository userRepository;
  private final HashService hashService;

  @Value("${app.admin.username:}")
  private String adminUsername;

  @Value("${app.admin.password:}")
  private String adminPassword;

  @Override
  @Transactional
  public void seed() {
    userRepository
        .findByUsername(adminUsername)
        .ifPresentOrElse(
            existingUser -> {
              if (!existingUser.isAdmin()) {
                existingUser.setAdmin(true);
                userRepository.save(existingUser);
              }
            },
            () -> {
              SystemUser user = new SystemUser();
              user.setUsername(adminUsername);
              user.setPassword(hashService.hash(adminPassword));
              user.setAdmin(true);
              userRepository.save(user);
            });
  }
}
