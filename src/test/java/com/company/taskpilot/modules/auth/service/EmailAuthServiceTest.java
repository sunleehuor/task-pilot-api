package com.company.taskpilot.modules.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.taskpilot.common.exceptions.BusinessException;
import com.company.taskpilot.common.exceptions.ResourceNotFoundException;
import com.company.taskpilot.common.libs.EmailService;
import com.company.taskpilot.common.libs.HashService;
import com.company.taskpilot.common.libs.JwtService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auditlog.service.AuditLogService;
import com.company.taskpilot.modules.auth.dto.AuthEmailLoginRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthEmailRegisterRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthEmailResendOtpRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthEmailVerifyOtpRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthForgotPasswordRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthResetPasswordRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthTokenResponseDto;
import com.company.taskpilot.modules.auth.enums.OtpPurpose;
import com.company.taskpilot.modules.auth.mapper.AuthMapper;
import com.company.taskpilot.modules.auth.service.EmailOtpService.PendingEmailRegistration;
import com.company.taskpilot.modules.user.entity.User;
import com.company.taskpilot.modules.user.repository.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmailAuthServiceTest {

  @Mock private JwtService jwtService;
  @Mock private HashService hashService;
  @Mock private UserRepository userRepository;
  @Mock private MessageService messageService;
  @Mock private AuditLogService auditLogService;
  @Mock private EmailOtpService emailOtpService;
  @Mock private EmailService emailService;

  private EmailAuthService emailAuthService;

  @BeforeEach
  void setUp() {
    emailAuthService =
        new EmailAuthService(
            jwtService,
            hashService,
            userRepository,
            new AuthMapper(),
            messageService,
            auditLogService,
            emailOtpService,
            emailService);
  }

  @Test
  void register_withNewEmail_savesPendingRegistrationAndSendsOtp() {
    AuthEmailRegisterRequestDto request =
        new AuthEmailRegisterRequestDto("User@Example.com", "123456", "Alice");

    when(emailOtpService.normalizeEmail("User@Example.com")).thenReturn("user@example.com");
    when(userRepository.existsByEmailIgnoreCase("user@example.com")).thenReturn(false);
    when(hashService.hash("123456")).thenReturn("hashed-password");
    when(emailOtpService.generateOtp()).thenReturn("123456");
    when(messageService.get("auth.otpEmailSubject")).thenReturn("Your verification OTP");
    when(messageService.get("auth.otpEmailBody", "123456")).thenReturn("Code: 123456");
    when(messageService.get("auth.otpSent")).thenReturn("OTP has been sent to your email");

    ApiResponse<Void> response = emailAuthService.register(request);

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.message()).isEqualTo("OTP has been sent to your email");
    verify(emailOtpService)
        .savePendingRegistration("user@example.com", "hashed-password", "Alice", "123456");
    verify(emailService).sendEmail("user@example.com", "Your verification OTP", "Code: 123456");
  }

  @Test
  void register_whenEmailAlreadyExists_throwsBusinessException() {
    AuthEmailRegisterRequestDto request =
        new AuthEmailRegisterRequestDto("user@example.com", "123456", "Alice");

    when(emailOtpService.normalizeEmail("user@example.com")).thenReturn("user@example.com");
    when(userRepository.existsByEmailIgnoreCase("user@example.com")).thenReturn(true);
    when(messageService.get("user.emailAlreadyExists")).thenReturn("Email address already exists");

    assertThatThrownBy(() -> emailAuthService.register(request))
        .isInstanceOf(BusinessException.class)
        .hasMessage("Email address already exists");
  }

  @Test
  void verifyRegistrationOtp_withValidOtp_createsUserAndReturnsTokens() {
    UUID uuid = UUID.randomUUID();
    AuthEmailVerifyOtpRequestDto request =
        new AuthEmailVerifyOtpRequestDto("user@example.com", "123456");
    PendingEmailRegistration pending =
        new PendingEmailRegistration("user@example.com", "hashed-password", "Alice", "123456");

    when(emailOtpService.normalizeEmail("user@example.com")).thenReturn("user@example.com");
    when(emailOtpService.getPendingRegistration("user@example.com"))
        .thenReturn(Optional.of(pending));
    when(userRepository.existsByEmailIgnoreCase("user@example.com")).thenReturn(false);
    when(userRepository.save(any(User.class)))
        .thenAnswer(
            invocation -> {
              User u = invocation.getArgument(0);
              u.setUuid(uuid);
              return u;
            });
    when(jwtService.generateUserAccessToken(uuid)).thenReturn("access-token");
    when(jwtService.generateUserRefreshToken(uuid)).thenReturn("refresh-token");
    when(jwtService.getUserRefreshExpirationMs()).thenReturn(604800000L);
    when(messageService.get("auth.registerSuccessful")).thenReturn("Registration successful");

    ApiResponse<AuthTokenResponseDto> response = emailAuthService.verifyRegistrationOtp(request);

    assertThat(response.status()).isEqualTo(201);
    assertThat(response.data().accessToken()).isEqualTo("access-token");
    assertThat(response.data().refreshToken()).isEqualTo("refresh-token");

    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(userCaptor.capture());
    assertThat(userCaptor.getValue().getEmail()).isEqualTo("user@example.com");
    verify(emailOtpService).deletePendingRegistration("user@example.com");
  }

  @Test
  void verifyRegistrationOtp_whenInvalidOtp_throwsBusinessException() {
    AuthEmailVerifyOtpRequestDto request =
        new AuthEmailVerifyOtpRequestDto("user@example.com", "999999");
    PendingEmailRegistration pending =
        new PendingEmailRegistration("user@example.com", "hashed-password", "Alice", "123456");

    when(emailOtpService.normalizeEmail("user@example.com")).thenReturn("user@example.com");
    when(emailOtpService.getPendingRegistration("user@example.com"))
        .thenReturn(Optional.of(pending));
    when(messageService.get("auth.invalidOrExpiredOtp")).thenReturn("Invalid or expired OTP");

    assertThatThrownBy(() -> emailAuthService.verifyRegistrationOtp(request))
        .isInstanceOf(BusinessException.class)
        .hasMessage("Invalid or expired OTP");
  }

  @Test
  void resendOtp_forRegister_generatesNewOtpAndSendsEmail() {
    AuthEmailResendOtpRequestDto request =
        new AuthEmailResendOtpRequestDto("user@example.com", OtpPurpose.REGISTER);
    PendingEmailRegistration pending =
        new PendingEmailRegistration("user@example.com", "hashed-password", "Alice", "111111");

    when(emailOtpService.normalizeEmail("user@example.com")).thenReturn("user@example.com");
    when(emailOtpService.getPendingRegistration("user@example.com"))
        .thenReturn(Optional.of(pending));
    when(emailOtpService.generateOtp()).thenReturn("222222");
    when(messageService.get("auth.otpEmailSubject")).thenReturn("Your verification OTP");
    when(messageService.get("auth.otpEmailBody", "222222")).thenReturn("Code: 222222");
    when(messageService.get("auth.otpResent")).thenReturn("A new OTP has been sent to your email");

    ApiResponse<Void> response = emailAuthService.resendOtp(request);

    assertThat(response.status()).isEqualTo(200);
    verify(emailOtpService)
        .savePendingRegistration("user@example.com", "hashed-password", "Alice", "222222");
    verify(emailService).sendEmail("user@example.com", "Your verification OTP", "Code: 222222");
  }

  @Test
  void login_withValidEmailAndPassword_returnsTokens() {
    UUID uuid = UUID.randomUUID();
    User user = buildUser(uuid, "user@example.com", true);
    AuthEmailLoginRequestDto request = new AuthEmailLoginRequestDto("user@example.com", "123456");

    when(emailOtpService.normalizeEmail("user@example.com")).thenReturn("user@example.com");
    when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
    when(hashService.verify("123456", "hashed-password")).thenReturn(true);
    when(jwtService.generateUserAccessToken(uuid)).thenReturn("access-token");
    when(jwtService.generateUserRefreshToken(uuid)).thenReturn("refresh-token");
    when(jwtService.getUserRefreshExpirationMs()).thenReturn(604800000L);
    when(messageService.get("login.successful")).thenReturn("Login Successful");

    ApiResponse<AuthTokenResponseDto> response = emailAuthService.login(request);

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.data().accessToken()).isEqualTo("access-token");
  }

  @Test
  void forgotPassword_whenUserExists_savesOtpAndSendsEmail() {
    User user = buildUser(UUID.randomUUID(), "user@example.com", true);
    AuthForgotPasswordRequestDto request = new AuthForgotPasswordRequestDto("user@example.com");

    when(emailOtpService.normalizeEmail("user@example.com")).thenReturn("user@example.com");
    when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
    when(emailOtpService.generateOtp()).thenReturn("654321");
    when(messageService.get("auth.forgotPasswordOtpEmailSubject"))
        .thenReturn("Your password reset OTP");
    when(messageService.get("auth.otpEmailBody", "654321")).thenReturn("Code: 654321");
    when(messageService.get("auth.otpSent")).thenReturn("OTP has been sent to your email");

    ApiResponse<Void> response = emailAuthService.forgotPassword(request);

    assertThat(response.status()).isEqualTo(200);
    verify(emailOtpService).saveForgotPasswordOtp("user@example.com", "654321");
    verify(emailService).sendEmail("user@example.com", "Your password reset OTP", "Code: 654321");
  }

  @Test
  void forgotPassword_whenUserNotFound_throwsResourceNotFoundException() {
    AuthForgotPasswordRequestDto request = new AuthForgotPasswordRequestDto("missing@example.com");
    when(emailOtpService.normalizeEmail("missing@example.com")).thenReturn("missing@example.com");
    when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> emailAuthService.forgotPassword(request))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("user.notFound");
  }

  @Test
  void resetPassword_withValidOtp_updatesPasswordAndDeletesOtp() {
    User user = buildUser(UUID.randomUUID(), "user@example.com", true);
    AuthResetPasswordRequestDto request =
        new AuthResetPasswordRequestDto("user@example.com", "654321", "newpass123");

    when(emailOtpService.normalizeEmail("user@example.com")).thenReturn("user@example.com");
    when(emailOtpService.getForgotPasswordOtp("user@example.com"))
        .thenReturn(Optional.of("654321"));
    when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
    when(hashService.hash("newpass123")).thenReturn("new-hashed-password");
    when(messageService.get("auth.passwordResetSuccessful"))
        .thenReturn("Password reset successful");

    ApiResponse<Void> response = emailAuthService.resetPassword(request);

    assertThat(response.status()).isEqualTo(200);
    assertThat(user.getPassword()).isEqualTo("new-hashed-password");
    verify(userRepository).save(eq(user));
    verify(emailOtpService).deleteForgotPasswordOtp("user@example.com");
  }

  private User buildUser(UUID uuid, String email, boolean enabled) {
    User user = new User();
    user.setId(1L);
    user.setUuid(uuid);
    user.setEmail(email);
    user.setPassword("hashed-password");
    user.setEnabled(enabled);
    return user;
  }
}
