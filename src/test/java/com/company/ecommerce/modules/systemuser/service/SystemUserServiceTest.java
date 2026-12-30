package com.company.ecommerce.modules.systemuser.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.ecommerce.common.exceptions.BusinessException;
import com.company.ecommerce.common.exceptions.ResourceNotFoundException;
import com.company.ecommerce.common.libs.HashService;
import com.company.ecommerce.common.libs.MessageService;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import com.company.ecommerce.modules.role.entity.Role;
import com.company.ecommerce.modules.role.repository.RoleRepository;
import com.company.ecommerce.modules.systemuser.dto.SystemUserChangePasswordRequestDto;
import com.company.ecommerce.modules.systemuser.dto.SystemUserCreateRequestDto;
import com.company.ecommerce.modules.systemuser.dto.SystemUserResponseDto;
import com.company.ecommerce.modules.systemuser.dto.SystemUserUpdateRequestDto;
import com.company.ecommerce.modules.systemuser.entity.SystemUser;
import com.company.ecommerce.modules.systemuser.mapper.SystemUserMapper;
import com.company.ecommerce.modules.systemuser.repository.SystemUserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SystemUserServiceTest {

  @Mock private SystemUserRepository systemUserRepository;
  @Mock private RoleRepository roleRepository;
  @Mock private HashService hashService;
  @Mock private MessageService messageService;
  @Mock private AuditLogService auditLogService;

  private SystemUserService systemUserService;

  @BeforeEach
  void setUp() {
    systemUserService =
        new SystemUserService(
            systemUserRepository,
            roleRepository,
            new SystemUserMapper(),
            hashService,
            messageService,
            auditLogService);
  }

  @Test
  void createSystemUser_hashesPasswordAndAssignsRole() {
    UUID roleUuid = UUID.randomUUID();
    UUID userUuid = UUID.randomUUID();
    Role role = new Role();
    role.setId(1L);
    role.setUuid(roleUuid);
    role.setName("Catalog Manager");

    when(systemUserRepository.existsByUsernameIgnoreCase("manager01")).thenReturn(false);
    when(roleRepository.findByUuid(roleUuid)).thenReturn(Optional.of(role));
    when(hashService.hash("secret123")).thenReturn("hashed-pw");
    when(messageService.get("systemUser.created")).thenReturn("System user created successfully");
    when(systemUserRepository.save(any(SystemUser.class)))
        .thenAnswer(
            invocation -> {
              SystemUser su = invocation.getArgument(0);
              su.setId(10L);
              su.setUuid(userUuid);
              su.setCreatedAt(Instant.now());
              su.setUpdatedAt(Instant.now());
              return su;
            });

    ApiResponse<SystemUserResponseDto> response =
        systemUserService.createSystemUser(
            new SystemUserCreateRequestDto("  manager01  ", "secret123", roleUuid));

    assertThat(response.status()).isEqualTo(201);
    assertThat(response.data().uuid()).isEqualTo(userUuid);
    assertThat(response.data().username()).isEqualTo("manager01");
    assertThat(response.data().isAdmin()).isFalse();
    assertThat(response.data().role().uuid()).isEqualTo(roleUuid);
    assertThat(response.data().role().name()).isEqualTo("Catalog Manager");
    verify(hashService).hash("secret123");
  }

  @Test
  void createSystemUser_whenRoleMissing_throwsResourceNotFound() {
    UUID roleUuid = UUID.randomUUID();
    when(systemUserRepository.existsByUsernameIgnoreCase("manager01")).thenReturn(false);
    when(roleRepository.findByUuid(roleUuid)).thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                systemUserService.createSystemUser(
                    new SystemUserCreateRequestDto("manager01", "secret123", roleUuid)))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("role.notFound");
  }

  @Test
  void updateSystemUser_changesUsernameAndRole() {
    UUID userUuid = UUID.randomUUID();
    UUID newRoleUuid = UUID.randomUUID();
    Role newRole = new Role();
    newRole.setUuid(newRoleUuid);
    newRole.setName("Order Manager");

    SystemUser existing = new SystemUser();
    existing.setUuid(userUuid);
    existing.setUsername("olduser");
    existing.setAdmin(false);

    when(systemUserRepository.findWithRoleByUuid(userUuid)).thenReturn(Optional.of(existing));
    when(systemUserRepository.existsByUsernameIgnoreCaseAndUuidNot("newuser", userUuid))
        .thenReturn(false);
    when(roleRepository.findByUuid(newRoleUuid)).thenReturn(Optional.of(newRole));
    when(systemUserRepository.save(existing)).thenReturn(existing);
    when(messageService.get("systemUser.updated")).thenReturn("System user updated successfully");

    ApiResponse<SystemUserResponseDto> response =
        systemUserService.updateSystemUser(
            userUuid, new SystemUserUpdateRequestDto("newuser", newRoleUuid));

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.data().username()).isEqualTo("newuser");
    assertThat(response.data().role().name()).isEqualTo("Order Manager");
  }

  @Test
  void updateSystemUser_whenTargetIsAdmin_throwsBusinessException() {
    UUID adminUuid = UUID.randomUUID();
    SystemUser admin = new SystemUser();
    admin.setUuid(adminUuid);
    admin.setAdmin(true);

    when(systemUserRepository.findWithRoleByUuid(adminUuid)).thenReturn(Optional.of(admin));

    assertThatThrownBy(
            () ->
                systemUserService.updateSystemUser(
                    adminUuid, new SystemUserUpdateRequestDto("renamed", UUID.randomUUID())))
        .isInstanceOf(BusinessException.class)
        .hasMessage("systemUser.cannotModifyAdmin");
  }

  @Test
  void disableSystemUser_whenTargetIsSelf_throwsBusinessException() {
    UUID selfUuid = UUID.randomUUID();
    SystemUser self = new SystemUser();
    self.setUuid(selfUuid);
    self.setAdmin(false);

    when(systemUserRepository.findWithRoleByUuid(selfUuid)).thenReturn(Optional.of(self));

    assertThatThrownBy(() -> systemUserService.disableSystemUser(selfUuid, selfUuid))
        .isInstanceOf(BusinessException.class)
        .hasMessage("systemUser.cannotDisableSelf");
  }

  @Test
  void deleteSystemUser_whenTargetIsAdmin_throwsBusinessException() {
    UUID adminUuid = UUID.randomUUID();
    SystemUser admin = new SystemUser();
    admin.setUuid(adminUuid);
    admin.setAdmin(true);

    when(systemUserRepository.findWithRoleByUuid(adminUuid)).thenReturn(Optional.of(admin));

    assertThatThrownBy(() -> systemUserService.deleteSystemUser(adminUuid, UUID.randomUUID()))
        .isInstanceOf(BusinessException.class)
        .hasMessage("systemUser.cannotDeleteAdmin");
  }

  @Test
  void deleteSystemUser_whenValidNonAdmin_deletesUser() {
    UUID targetUuid = UUID.randomUUID();
    UUID actorUuid = UUID.randomUUID();
    SystemUser target = new SystemUser();
    target.setUuid(targetUuid);
    target.setAdmin(false);

    when(systemUserRepository.findWithRoleByUuid(targetUuid)).thenReturn(Optional.of(target));
    when(messageService.get("systemUser.deleted")).thenReturn("System user deleted successfully");

    ApiResponse<Void> response = systemUserService.deleteSystemUser(targetUuid, actorUuid);

    assertThat(response.status()).isEqualTo(200);
    verify(systemUserRepository).delete(target);
  }

  @Test
  void changePassword_whenValid_hashesNewPassword() {
    UUID targetUuid = UUID.randomUUID();
    SystemUser target = new SystemUser();
    target.setUuid(targetUuid);
    target.setAdmin(false);

    when(systemUserRepository.findWithRoleByUuid(targetUuid)).thenReturn(Optional.of(target));
    when(hashService.hash("newSecret123")).thenReturn("new-hash");
    when(messageService.get("systemUser.passwordChanged"))
        .thenReturn("System user password changed successfully");

    ApiResponse<Void> response =
        systemUserService.changePassword(
            targetUuid, new SystemUserChangePasswordRequestDto("newSecret123"), UUID.randomUUID());

    assertThat(response.status()).isEqualTo(200);
    assertThat(target.getPassword()).isEqualTo("new-hash");
    verify(systemUserRepository).save(target);
  }
}
