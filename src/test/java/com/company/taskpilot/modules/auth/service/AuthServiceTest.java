package com.company.taskpilot.modules.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.taskpilot.common.exceptions.BusinessException;
import com.company.taskpilot.common.exceptions.ResourceNotFoundException;
import com.company.taskpilot.common.libs.HashService;
import com.company.taskpilot.common.libs.JwtService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auditlog.service.AuditLogService;
import com.company.taskpilot.modules.auth.dto.AuthLoginRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthProfileResponseDto;
import com.company.taskpilot.modules.auth.dto.AuthRefreshRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthRegisterRequestDto;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  @Mock private JwtService jwtService;
  @Mock private HashService hashService;
  @Mock private UserRepository userRepository;
  @Mock private MessageService messageService;
  @Mock private AuditLogService auditLogService;

  private AuthService authService;

  @BeforeEach
  void setUp() {
    authService =
        new AuthService(
            jwtService,
            hashService,
            userRepository,
            new AuthMapper(),
            messageService,
            auditLogService);
  }

  @Test
  void login_withValidCredentialsAndEnabledUser_returnsTokens() {
    UUID uuid = UUID.randomUUID();
    User user = buildUser(uuid, true);
    AuthLoginRequestDto request = new AuthLoginRequestDto("855", "12345678", "123456");

    when(userRepository.findByPhoneCodeAndPhoneNumber("855", "12345678"))
        .thenReturn(Optional.of(user));
    when(hashService.verify("123456", "hashed-password")).thenReturn(true);
    when(jwtService.generateUserAccessToken(uuid)).thenReturn("access-token");
    when(jwtService.generateUserRefreshToken(uuid)).thenReturn("refresh-token");
    when(jwtService.getUserRefreshExpirationMs()).thenReturn(604800000L);
    when(messageService.get("login.successful")).thenReturn("Login Successful");

    ApiResponse<AuthTokenResponseDto> response = authService.login(request);

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.message()).isEqualTo("Login Successful");
    assertThat(response.data().accessToken()).isEqualTo("access-token");
    assertThat(response.data().refreshToken()).isEqualTo("refresh-token");
    assertThat(response.data().expiredIn()).isEqualTo(604800000L);
  }

  @Test
  void login_whenUserNotFound_throwsBusinessException() {
    AuthLoginRequestDto request = new AuthLoginRequestDto("855", "12345678", "123456");
    when(userRepository.findByPhoneCodeAndPhoneNumber("855", "12345678"))
        .thenReturn(Optional.empty());
    when(messageService.get("login.incorrectPhoneOrPassword"))
        .thenReturn("Incorrect phone number or password");

    assertThatThrownBy(() -> authService.login(request))
        .isInstanceOf(BusinessException.class)
        .hasMessage("Incorrect phone number or password");
  }

  @Test
  void login_whenPasswordIncorrect_throwsBusinessException() {
    User user = buildUser(UUID.randomUUID(), true);
    AuthLoginRequestDto request = new AuthLoginRequestDto("855", "12345678", "wrong");

    when(userRepository.findByPhoneCodeAndPhoneNumber("855", "12345678"))
        .thenReturn(Optional.of(user));
    when(hashService.verify("wrong", "hashed-password")).thenReturn(false);
    when(messageService.get("login.incorrectPhoneOrPassword"))
        .thenReturn("Incorrect phone number or password");

    assertThatThrownBy(() -> authService.login(request))
        .isInstanceOf(BusinessException.class)
        .hasMessage("Incorrect phone number or password");
  }

  @Test
  void login_whenUserDisabled_throwsBusinessException() {
    User user = buildUser(UUID.randomUUID(), false);
    AuthLoginRequestDto request = new AuthLoginRequestDto("855", "12345678", "123456");

    when(userRepository.findByPhoneCodeAndPhoneNumber("855", "12345678"))
        .thenReturn(Optional.of(user));
    when(hashService.verify("123456", "hashed-password")).thenReturn(true);
    when(messageService.get("login.accountDisabled")).thenReturn("User account is disabled");

    assertThatThrownBy(() -> authService.login(request))
        .isInstanceOf(BusinessException.class)
        .hasMessage("User account is disabled");
  }

  @Test
  void register_withNewPhone_savesUserAndReturnsTokens() {
    UUID uuid = UUID.randomUUID();
    AuthRegisterRequestDto request =
        new AuthRegisterRequestDto("855", "12345678", "123456", "John Doe");
    User savedUser = buildUser(uuid, true);

    when(userRepository.existsByPhoneCodeAndPhoneNumber("855", "12345678")).thenReturn(false);
    when(hashService.hash("123456")).thenReturn("hashed-password");
    when(userRepository.save(any(User.class))).thenReturn(savedUser);
    when(jwtService.generateUserAccessToken(uuid)).thenReturn("access-token");
    when(jwtService.generateUserRefreshToken(uuid)).thenReturn("refresh-token");
    when(jwtService.getUserRefreshExpirationMs()).thenReturn(604800000L);
    when(messageService.get("auth.registerSuccessful")).thenReturn("Registration successful");

    ApiResponse<AuthTokenResponseDto> response = authService.register(request);

    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(userCaptor.capture());
    assertThat(userCaptor.getValue().getPhoneCode()).isEqualTo("855");
    assertThat(userCaptor.getValue().getPhoneNumber()).isEqualTo("12345678");
    assertThat(userCaptor.getValue().getName()).isEqualTo("John Doe");
    assertThat(userCaptor.getValue().getPassword()).isEqualTo("hashed-password");
    assertThat(userCaptor.getValue().isEnabled()).isTrue();

    assertThat(response.status()).isEqualTo(201);
    assertThat(response.message()).isEqualTo("Registration successful");
    assertThat(response.data().accessToken()).isEqualTo("access-token");
    assertThat(response.data().refreshToken()).isEqualTo("refresh-token");
    assertThat(response.data().expiredIn()).isEqualTo(604800000L);
  }

  @Test
  void register_whenPhoneAlreadyExists_throwsBusinessException() {
    AuthRegisterRequestDto request = new AuthRegisterRequestDto("855", "12345678", "123456", null);
    when(userRepository.existsByPhoneCodeAndPhoneNumber("855", "12345678")).thenReturn(true);
    when(messageService.get("user.phoneAlreadyExists"))
        .thenReturn("Phone code and phone number already exist");

    assertThatThrownBy(() -> authService.register(request))
        .isInstanceOf(BusinessException.class)
        .hasMessage("Phone code and phone number already exist");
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
    assertThat(response.data().phoneCode()).isEqualTo("855");
    assertThat(response.data().phoneNumber()).isEqualTo("12345678");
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
    user.setPhoneCode("855");
    user.setPhoneNumber("12345678");
    user.setName("John Doe");
    user.setPassword("hashed-password");
    user.setEnabled(enabled);
    user.setCreatedAt(Instant.now());
    user.setUpdatedAt(Instant.now());
    return user;
  }
}
