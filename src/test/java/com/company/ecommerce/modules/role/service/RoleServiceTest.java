package com.company.ecommerce.modules.role.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.ecommerce.common.exceptions.BusinessException;
import com.company.ecommerce.common.exceptions.ResourceNotFoundException;
import com.company.ecommerce.common.libs.MessageService;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import com.company.ecommerce.modules.role.dto.PermissionResponseDto;
import com.company.ecommerce.modules.role.dto.RoleAssignPermissionsRequestDto;
import com.company.ecommerce.modules.role.dto.RoleCreateRequestDto;
import com.company.ecommerce.modules.role.dto.RoleResponseDto;
import com.company.ecommerce.modules.role.dto.RoleUpdateRequestDto;
import com.company.ecommerce.modules.role.entity.Permission;
import com.company.ecommerce.modules.role.entity.Role;
import com.company.ecommerce.modules.role.mapper.RoleMapper;
import com.company.ecommerce.modules.role.repository.PermissionRepository;
import com.company.ecommerce.modules.role.repository.RoleRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

  @Mock private RoleRepository roleRepository;
  @Mock private PermissionRepository permissionRepository;
  @Mock private MessageService messageService;
  @Mock private AuditLogService auditLogService;

  private RoleService roleService;

  @BeforeEach
  void setUp() {
    roleService =
        new RoleService(
            roleRepository,
            permissionRepository,
            new RoleMapper(),
            messageService,
            auditLogService);
  }

  @Test
  void createRole_whenNameIsUnique_returnsCreatedResponse() {
    RoleCreateRequestDto request =
        new RoleCreateRequestDto("  Catalog Manager  ", "  Manages catalog  ");
    UUID roleUuid = UUID.randomUUID();
    when(roleRepository.existsByNameIgnoreCase("Catalog Manager")).thenReturn(false);
    when(messageService.get("role.created")).thenReturn("Role created successfully");
    when(roleRepository.save(any(Role.class)))
        .thenAnswer(
            invocation -> {
              Role role = invocation.getArgument(0);
              role.setId(1L);
              role.setUuid(roleUuid);
              role.setCreatedAt(Instant.now());
              role.setUpdatedAt(Instant.now());
              return role;
            });

    ApiResponse<RoleResponseDto> response = roleService.createRole(request);

    assertThat(response.status()).isEqualTo(201);
    assertThat(response.data().uuid()).isEqualTo(roleUuid);
    assertThat(response.data().name()).isEqualTo("Catalog Manager");
    assertThat(response.data().description()).isEqualTo("Manages catalog");
  }

  @Test
  void createRole_whenNameExists_throwsBusinessException() {
    when(roleRepository.existsByNameIgnoreCase("Admin")).thenReturn(true);

    assertThatThrownBy(() -> roleService.createRole(new RoleCreateRequestDto("Admin", null)))
        .isInstanceOf(BusinessException.class)
        .hasMessage("role.nameAlreadyExists");
  }

  @Test
  void updateRole_whenValid_updatesAndReturnsOk() {
    UUID roleUuid = UUID.randomUUID();
    Role existing = new Role();
    existing.setId(1L);
    existing.setUuid(roleUuid);
    existing.setName("Old Name");

    when(roleRepository.findWithPermissionsByUuid(roleUuid)).thenReturn(Optional.of(existing));
    when(roleRepository.existsByNameIgnoreCaseAndUuidNot("New Name", roleUuid)).thenReturn(false);
    when(messageService.get("role.updated")).thenReturn("Role updated successfully");
    when(roleRepository.save(existing)).thenReturn(existing);

    ApiResponse<RoleResponseDto> response =
        roleService.updateRole(roleUuid, new RoleUpdateRequestDto("New Name", "Updated desc"));

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.data().name()).isEqualTo("New Name");
    assertThat(response.data().description()).isEqualTo("Updated desc");
  }

  @Test
  void assignPermissions_replacesRolePermissions() {
    UUID roleUuid = UUID.randomUUID();
    UUID permUuid1 = UUID.randomUUID();
    UUID permUuid2 = UUID.randomUUID();

    Permission oldPerm = new Permission();
    oldPerm.setUuid(UUID.randomUUID());
    oldPerm.setResource("Old");
    oldPerm.setAction("READ");

    Role role = new Role();
    role.setId(1L);
    role.setUuid(roleUuid);
    role.setName("Editor");
    role.getPermissions().add(oldPerm);

    Permission p1 = new Permission();
    p1.setUuid(permUuid1);
    p1.setResource("User");
    p1.setAction("READ");

    Permission p2 = new Permission();
    p2.setUuid(permUuid2);
    p2.setResource("Role");
    p2.setAction("WRITE");

    when(roleRepository.findWithPermissionsByUuid(roleUuid)).thenReturn(Optional.of(role));
    when(permissionRepository.findAllByUuidIn(Set.of(permUuid1, permUuid2)))
        .thenReturn(List.of(p1, p2));
    when(roleRepository.save(role)).thenReturn(role);
    when(messageService.get("role.permissionsAssigned"))
        .thenReturn("Role permissions updated successfully");

    ApiResponse<RoleResponseDto> response =
        roleService.assignPermissions(
            roleUuid, new RoleAssignPermissionsRequestDto(List.of(permUuid1, permUuid2)));

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.data().permissions()).hasSize(2);
    assertThat(role.getPermissions()).containsExactlyInAnyOrder(p1, p2);
  }

  @Test
  void assignPermissions_whenAnyPermissionMissing_throwsResourceNotFound() {
    UUID roleUuid = UUID.randomUUID();
    UUID missingPermUuid = UUID.randomUUID();
    Role role = new Role();
    role.setUuid(roleUuid);

    when(roleRepository.findWithPermissionsByUuid(roleUuid)).thenReturn(Optional.of(role));
    when(permissionRepository.findAllByUuidIn(Set.of(missingPermUuid))).thenReturn(List.of());

    assertThatThrownBy(
            () ->
                roleService.assignPermissions(
                    roleUuid, new RoleAssignPermissionsRequestDto(List.of(missingPermUuid))))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("permission.notFound");
  }

  @Test
  void deleteRole_clearsPermissionsAndDeletesRole() {
    UUID roleUuid = UUID.randomUUID();
    Permission perm = new Permission();
    perm.setUuid(UUID.randomUUID());
    perm.setResource("User");
    perm.setAction("READ");

    Role role = new Role();
    role.setId(1L);
    role.setUuid(roleUuid);
    role.setName("Temp");
    role.getPermissions().add(perm);

    when(roleRepository.findWithPermissionsByUuid(roleUuid)).thenReturn(Optional.of(role));
    when(messageService.get("role.deleted")).thenReturn("Role deleted successfully");

    ApiResponse<Void> response = roleService.deleteRole(roleUuid);

    assertThat(response.status()).isEqualTo(200);
    assertThat(role.getPermissions()).isEmpty();
    verify(roleRepository).delete(role);
  }

  @Test
  void listPermissions_returnsPaginatedPermissions() {
    Permission perm = new Permission();
    perm.setUuid(UUID.randomUUID());
    perm.setResource("User");
    perm.setAction("READ");
    Pageable pageable = PageRequest.of(0, 20);
    Page<Permission> page = new PageImpl<>(List.of(perm), pageable, 1);

    when(permissionRepository.findAll(pageable)).thenReturn(page);
    when(messageService.get("permission.listed")).thenReturn("Permissions retrieved successfully");

    ApiResponse<List<PermissionResponseDto>> response = roleService.listPermissions(pageable);

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.data()).hasSize(1);
    assertThat(response.data().getFirst().resource()).isEqualTo("User");
    assertThat(response.data().getFirst().action()).isEqualTo("READ");
  }
}
