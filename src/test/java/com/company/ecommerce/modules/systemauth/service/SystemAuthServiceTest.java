package com.company.ecommerce.modules.systemauth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.company.ecommerce.common.exceptions.BusinessException;
import com.company.ecommerce.common.exceptions.ResourceNotFoundException;
import com.company.ecommerce.common.libs.HashService;
import com.company.ecommerce.common.libs.JwtService;
import com.company.ecommerce.common.libs.MessageService;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import com.company.ecommerce.modules.role.entity.Permission;
import com.company.ecommerce.modules.role.entity.Role;
import com.company.ecommerce.modules.role.enums.SystemPermission;
import com.company.ecommerce.modules.systemauth.dto.SystemUserLoginRequestDto;
import com.company.ecommerce.modules.systemauth.dto.SystemUserLoginResponseDto;
import com.company.ecommerce.modules.systemauth.dto.SystemUserProfileResponseDto;
import com.company.ecommerce.modules.systemauth.dto.SystemUserRefreshRequestDto;
import com.company.ecommerce.modules.systemauth.mapper.SystemAuthMapper;
import com.company.ecommerce.modules.systemuser.entity.SystemUser;
import com.company.ecommerce.modules.systemuser.repository.SystemUserRepository;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SystemAuthServiceTest {

  @Mock private JwtService jwtService;
  @Mock private HashService hashService;
  @Mock private SystemUserRepository systemUserRepository;
  @Mock private MessageService messageService;
  @Mock private AuditLogService auditLogService;

  private SystemAuthService systemAuthService;

  @BeforeEach
  void setUp() {
    systemAuthService =
        new SystemAuthService(
            jwtService,
            hashService,
            systemUserRepository,
            new SystemAuthMapper(),
            messageService,
            auditLogService);
  }

  @Test
  void systemAuthLogin_returnsTokensAndSystemRefreshExpiration() {
    UUID uuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(uuid);
    systemUser.setUsername("superadmin");
    systemUser.setPassword("hashed-password");
    systemUser.setEnabled(true);

    when(systemUserRepository.findByUsername("superadmin")).thenReturn(Optional.of(systemUser));
    when(hashService.verify("123456", "hashed-password")).thenReturn(true);
    when(jwtService.generateSystemAccessToken(uuid)).thenReturn("sys-access");
    when(jwtService.generateSystemRefreshToken(uuid)).thenReturn("sys-refresh");
    when(jwtService.getSystemRefreshExpirationMs()).thenReturn(604800000L);
    when(messageService.get("login.successful")).thenReturn("Login Successful");

    ApiResponse<SystemUserLoginResponseDto> response =
        systemAuthService.systemAuthLogin(new SystemUserLoginRequestDto("superadmin", "123456"));

    assertThat(response.status()).isEqualTo(201);
    assertThat(response.data().accessToken()).isEqualTo("sys-access");
    assertThat(response.data().refreshToken()).isEqualTo("sys-refresh");
    assertThat(response.data().expiredIn()).isEqualTo(604800000L);
  }

  @Test
  void systemAuthLogin_whenSystemUserDisabled_throwsBusinessException() {
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(UUID.randomUUID());
    systemUser.setUsername("staff01");
    systemUser.setPassword("hashed-password");
    systemUser.setEnabled(false);

    when(systemUserRepository.findByUsername("staff01")).thenReturn(Optional.of(systemUser));
    when(hashService.verify("123456", "hashed-password")).thenReturn(true);

    assertThatThrownBy(
            () ->
                systemAuthService.systemAuthLogin(
                    new SystemUserLoginRequestDto("staff01", "123456")))
        .isInstanceOf(BusinessException.class)
        .hasMessage("login.accountDisabled");
  }

  @Test
  void systemAuthRefresh_returnsNewTokensAndSystemRefreshExpiration() {
    UUID uuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(uuid);
    systemUser.setUsername("superadmin");
    systemUser.setEnabled(true);

    when(jwtService.extractSystemRefreshUuid("old-refresh")).thenReturn(uuid);
    when(systemUserRepository.findByUuid(uuid)).thenReturn(Optional.of(systemUser));
    when(jwtService.isSystemRefreshTokenValid("old-refresh", uuid)).thenReturn(true);
    when(jwtService.generateSystemAccessToken(uuid)).thenReturn("new-sys-access");
    when(jwtService.generateSystemRefreshToken(uuid)).thenReturn("new-sys-refresh");
    when(jwtService.getSystemRefreshExpirationMs()).thenReturn(604800000L);
    when(messageService.get("login.refreshSuccessful")).thenReturn("Token refreshed successfully");

    ApiResponse<SystemUserLoginResponseDto> response =
        systemAuthService.systemAuthRefresh(new SystemUserRefreshRequestDto("old-refresh"));

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.data().accessToken()).isEqualTo("new-sys-access");
    assertThat(response.data().refreshToken()).isEqualTo("new-sys-refresh");
    assertThat(response.data().expiredIn()).isEqualTo(604800000L);
  }

  @Test
  void getProfile_returnsProfileWithoutIdOrPassword() {
    UUID uuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setId(99L);
    systemUser.setUuid(uuid);
    systemUser.setUsername("superadmin");
    systemUser.setPassword("hashed-password");
    systemUser.setEnabled(true);

    when(systemUserRepository.findByUuid(uuid)).thenReturn(Optional.of(systemUser));
    when(messageService.get("systemUser.profileFetched"))
        .thenReturn("System user profile retrieved successfully");

    ApiResponse<SystemUserProfileResponseDto> response = systemAuthService.getProfile(uuid);

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.message()).isEqualTo("System user profile retrieved successfully");
    assertThat(response.data().uuid()).isEqualTo(uuid);
    assertThat(response.data().username()).isEqualTo("superadmin");
    assertThat(response.data().enabled()).isTrue();
    assertThat(response.data().isAdmin()).isFalse();
    assertThat(response.data().permissions()).isEmpty();
  }

  @Test
  void getProfile_whenAdmin_returnsAllSystemPermissions() {
    UUID uuid = UUID.randomUUID();
    SystemUser admin = new SystemUser();
    admin.setUuid(uuid);
    admin.setUsername("superadmin");
    admin.setEnabled(true);
    admin.setAdmin(true);

    when(systemUserRepository.findByUuid(uuid)).thenReturn(Optional.of(admin));
    when(messageService.get("systemUser.profileFetched"))
        .thenReturn("System user profile retrieved successfully");

    ApiResponse<SystemUserProfileResponseDto> response = systemAuthService.getProfile(uuid);

    assertThat(response.data().isAdmin()).isTrue();
    assertThat(response.data().permissions())
        .hasSize(SystemPermission.values().length)
        .contains("User:READ", "Role:ASSIGN_PERMISSION", "System User:WRITE");
  }

  @Test
  void getProfile_whenNonAdminWithRole_returnsRolePermissions() {
    UUID uuid = UUID.randomUUID();
    Permission p1 = new Permission();
    p1.setResource("User");
    p1.setAction("READ");
    Permission p2 = new Permission();
    p2.setResource("Role");
    p2.setAction("WRITE");

    Role role = new Role();
    role.setPermissions(Set.of(p1, p2));

    SystemUser staff = new SystemUser();
    staff.setUuid(uuid);
    staff.setUsername("staff01");
    staff.setEnabled(true);
    staff.setAdmin(false);
    staff.setRole(role);

    when(systemUserRepository.findByUuid(uuid)).thenReturn(Optional.of(staff));
    when(messageService.get("systemUser.profileFetched"))
        .thenReturn("System user profile retrieved successfully");

    ApiResponse<SystemUserProfileResponseDto> response = systemAuthService.getProfile(uuid);

    assertThat(response.data().isAdmin()).isFalse();
    assertThat(response.data().permissions()).containsExactly("Role:WRITE", "User:READ");
  }

  @Test
  void getProfile_whenSystemUserNotFound_throwsResourceNotFoundException() {
    UUID uuid = UUID.randomUUID();
    when(systemUserRepository.findByUuid(uuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> systemAuthService.getProfile(uuid))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("systemUser.notFound");
  }

  @Test
  void getProfile_whenSystemUserDisabled_throwsResourceNotFoundException() {
    UUID uuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(uuid);
    systemUser.setUsername("superadmin");
    systemUser.setEnabled(false);

    when(systemUserRepository.findByUuid(uuid)).thenReturn(Optional.of(systemUser));

    assertThatThrownBy(() -> systemAuthService.getProfile(uuid))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("systemUser.notFound");
  }

  @Test
  void getProfile_whenUuidNull_throwsResourceNotFoundException() {
    assertThatThrownBy(() -> systemAuthService.getProfile(null))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("systemUser.notFound");
  }
}
