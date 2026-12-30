package com.company.ecommerce.modules.role.seeder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.ecommerce.modules.role.entity.Permission;
import com.company.ecommerce.modules.role.enums.SystemPermission;
import com.company.ecommerce.modules.role.repository.PermissionRepository;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PermissionSeederTest {

  @Mock private PermissionRepository permissionRepository;

  private PermissionSeeder permissionSeeder;

  @BeforeEach
  void setUp() {
    permissionSeeder = new PermissionSeeder(permissionRepository);
  }

  @Test
  void seed_whenDatabaseIsEmpty_insertsAllEnumPermissions() {
    when(permissionRepository.findAll()).thenReturn(List.of());

    permissionSeeder.seed();

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Permission>> captor = ArgumentCaptor.forClass(List.class);
    verify(permissionRepository).saveAll(captor.capture());
    assertThat(captor.getValue()).hasSize(SystemPermission.values().length);
  }

  @Test
  void seed_whenAllPermissionsExist_doesNotSaveDuplicates() {
    List<Permission> existing =
        Arrays.stream(SystemPermission.values())
            .map(
                p -> {
                  Permission entity = new Permission();
                  entity.setResource(p.getResource());
                  entity.setAction(p.getAction());
                  return entity;
                })
            .toList();
    when(permissionRepository.findAll()).thenReturn(existing);

    permissionSeeder.seed();

    verify(permissionRepository, never()).saveAll(anyList());
  }
}
