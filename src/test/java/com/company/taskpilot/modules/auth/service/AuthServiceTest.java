package com.company.taskpilot.modules.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.company.taskpilot.common.exceptions.BusinessException;
import com.company.taskpilot.common.exceptions.ResourceNotFoundException;
import com.company.taskpilot.common.libs.JwtService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auditlog.service.AuditLogService;
import com.company.taskpilot.modules.auth.dto.AuthProfileResponseDto;
import com.company.taskpilot.modules.auth.dto.AuthRefreshRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthTokenResponseDto;
import com.company.taskpilot.modules.auth.mapper.AuthMapper;
import com.company.taskpilot.modules.user.entity.User;
import com.company.taskpilot.modules.user.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  @Mock private JwtService jwtService;
  @Mock private UserRepository userRepository;
  @Mock private MessageService messageService;
  @Mock private AuditLogService auditLogService;

  private AuthService authService;

  @BeforeEach
  void setUp() {
    authService =
        new AuthService(
            jwtService, userRepository, new AuthMapper(), messageService, auditLogService);
  }

  @Test
  void refresh_withValidRefreshToken_returnsNewTokens() {
    UUID uuid = UUID.randomUUID();
    User user = buildUser(uuid, true);
    AuthRefreshRequestDto request = new AuthRefreshRequestDto("valid-refresh");

    when(jwtService.extractUserRefreshUuid("valid-refresh")).thenReturn(uuid);
    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(user));
    when(jwtService.isUserRefreshTokenValid("valid-refresh", uuid)).thenReturn(true);
    when(jwtService.generateUserAccessToken(uuid)).thenReturn("new-access");
    when(jwtService.generateUserRefreshToken(uuid)).thenReturn("new-refresh");
    when(jwtService.getUserRefreshExpirationMs()).thenReturn(604800000L);
    when(messageService.get("login.refreshSuccessful")).thenReturn("Token refreshed successfully");

    ApiResponse<AuthTokenResponseDto> response = authService.refresh(request);

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.data().accessToken()).isEqualTo("new-access");
    assertThat(response.data().refreshToken()).isEqualTo("new-refresh");
    assertThat(response.data().expiredIn()).isEqualTo(604800000L);
  }

  @Test
  void refresh_whenTokenThrowsJwtException_throwsBusinessException() {
    AuthRefreshRequestDto request = new AuthRefreshRequestDto("bad-token");
    when(jwtService.extractUserRefreshUuid("bad-token")).thenThrow(new JwtException("invalid"));
    when(messageService.get("login.invalidRefreshToken"))
        .thenReturn("Invalid or expired refresh token");

    assertThatThrownBy(() -> authService.refresh(request))
        .isInstanceOf(BusinessException.class)
        .hasMessage("Invalid or expired refresh token");
  }

  @Test
  void refresh_whenUserDisabled_throwsBusinessException() {
    UUID uuid = UUID.randomUUID();
    User user = buildUser(uuid, false);
    AuthRefreshRequestDto request = new AuthRefreshRequestDto("valid-refresh");

    when(jwtService.extractUserRefreshUuid("valid-refresh")).thenReturn(uuid);
    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(user));
    when(messageService.get("login.invalidRefreshToken"))
        .thenReturn("Invalid or expired refresh token");

    assertThatThrownBy(() -> authService.refresh(request))
        .isInstanceOf(BusinessException.class)
        .hasMessage("Invalid or expired refresh token");
  }

  @Test
  void getProfile_returnsProfileWithoutIdOrPassword() {
    UUID uuid = UUID.randomUUID();
    User user = buildUser(uuid, true);

    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(user));
    when(messageService.get("user.profileFetched"))
        .thenReturn("User profile retrieved successfully");

    ApiResponse<AuthProfileResponseDto> response = authService.getProfile(uuid);

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.message()).isEqualTo("User profile retrieved successfully");
    assertThat(response.data().uuid()).isEqualTo(uuid);
    assertThat(response.data().email()).isEqualTo("john@example.com");
    assertThat(response.data().name()).isEqualTo("John Doe");
    assertThat(response.data().enabled()).isTrue();
  }

  @Test
  void getProfile_whenUserNotFound_throwsResourceNotFoundException() {
    UUID uuid = UUID.randomUUID();
    when(userRepository.findByUuid(uuid)).thenReturn(Optional.empty());
    when(messageService.get("user.notFound")).thenReturn("User not found");

    assertThatThrownBy(() -> authService.getProfile(uuid))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("User not found");
  }

  @Test
  void getProfile_whenUserDisabled_throwsResourceNotFoundException() {
    UUID uuid = UUID.randomUUID();
    User user = buildUser(uuid, false);
    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(user));
    when(messageService.get("user.notFound")).thenReturn("User not found");

    assertThatThrownBy(() -> authService.getProfile(uuid))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("User not found");
  }

  @Test
  void getProfile_whenUuidNull_throwsResourceNotFoundException() {
    when(messageService.get("user.notFound")).thenReturn("User not found");

    assertThatThrownBy(() -> authService.getProfile(null))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("User not found");
  }

  private User buildUser(UUID uuid, boolean enabled) {
    User user = new User();
    user.setId(99L);
    user.setUuid(uuid);
    user.setEmail("john@example.com");
    user.setName("John Doe");
    user.setPassword("hashed-password");
    user.setEnabled(enabled);
    user.setCreatedAt(Instant.now());
    user.setUpdatedAt(Instant.now());
    return user;
  }
}
