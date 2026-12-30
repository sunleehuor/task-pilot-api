package com.company.ecommerce.modules.systemuser.seeder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.ecommerce.common.libs.HashService;
import com.company.ecommerce.modules.systemuser.entity.SystemUser;
import com.company.ecommerce.modules.systemuser.repository.SystemUserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class SystemUserSeederTest {

  @Mock private SystemUserRepository userRepository;
  @Mock private HashService hashService;

  private SystemUserSeeder seeder;

  @BeforeEach
  void setUp() {
    seeder = new SystemUserSeeder(userRepository, hashService);
    ReflectionTestUtils.setField(seeder, "adminUsername", "superadmin");
    ReflectionTestUtils.setField(seeder, "adminPassword", "secret123");
  }

  @Test
  void seed_whenAdminDoesNotExist_createsAdminWithIsAdminTrue() {
    when(userRepository.findByUsername("superadmin")).thenReturn(Optional.empty());
    when(hashService.hash("secret123")).thenReturn("hashed-pw");

    seeder.seed();

    ArgumentCaptor<SystemUser> captor = ArgumentCaptor.forClass(SystemUser.class);
    verify(userRepository).save(captor.capture());
    assertThat(captor.getValue().getUsername()).isEqualTo("superadmin");
    assertThat(captor.getValue().getPassword()).isEqualTo("hashed-pw");
    assertThat(captor.getValue().isAdmin()).isTrue();
  }

  @Test
  void seed_whenAdminExistsWithIsAdminFalse_updatesIsAdminToTrue() {
    SystemUser existing = new SystemUser();
    existing.setUsername("superadmin");
    existing.setAdmin(false);
    when(userRepository.findByUsername("superadmin")).thenReturn(Optional.of(existing));

    seeder.seed();

    assertThat(existing.isAdmin()).isTrue();
    verify(userRepository).save(existing);
  }

  @Test
  void seed_whenAdminExistsWithIsAdminTrue_doesNotSaveAgain() {
    SystemUser existing = new SystemUser();
    existing.setUsername("superadmin");
    existing.setAdmin(true);
    when(userRepository.findByUsername("superadmin")).thenReturn(Optional.of(existing));

    seeder.seed();

    verify(userRepository, never()).save(any());
  }
}
