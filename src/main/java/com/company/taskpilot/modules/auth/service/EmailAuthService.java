package com.company.taskpilot.modules.auth.service;

import com.company.taskpilot.common.exceptions.BusinessException;
import com.company.taskpilot.common.exceptions.ResourceNotFoundException;
import com.company.taskpilot.common.libs.EmailService;
import com.company.taskpilot.common.libs.HashService;
import com.company.taskpilot.common.libs.JwtService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auditlog.dto.AuditEvent;
import com.company.taskpilot.modules.auditlog.enums.ActorType;
import com.company.taskpilot.modules.auditlog.enums.AuditAction;
import com.company.taskpilot.modules.auditlog.enums.AuditModule;
import com.company.taskpilot.modules.auditlog.service.AuditLogService;
import com.company.taskpilot.modules.auth.dto.AuthEmailLoginRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthEmailRegisterRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthEmailResendOtpRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthEmailVerifyOtpRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthForgotPasswordRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthResetPasswordRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthTokenResponseDto;
import com.company.taskpilot.modules.auth.mapper.AuthMapper;
import com.company.taskpilot.modules.auth.service.EmailOtpService.PendingEmailRegistration;
import com.company.taskpilot.modules.user.entity.User;
import com.company.taskpilot.modules.user.repository.UserRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Handles end-user email registration, OTP verification/resend, login, and password reset. */
@Service
@RequiredArgsConstructor
public class EmailAuthService {

  private final JwtService jwtService;
  private final HashService hashService;
  private final UserRepository userRepository;
  private final AuthMapper authMapper;
  private final MessageService messageService;
  private final AuditLogService auditLogService;
  private final EmailOtpService emailOtpService;
  private final EmailService emailService;

  public ApiResponse<Void> register(AuthEmailRegisterRequestDto payload) {
    String email = emailOtpService.normalizeEmail(payload.email());
    if (userRepository.existsByEmailIgnoreCase(email)) {
      throw new BusinessException(messageService.get("user.emailAlreadyExists"));
    }

    String otp = emailOtpService.generateOtp();
    emailOtpService.savePendingRegistration(
        email, hashService.hash(payload.password()), payload.name(), otp);
    sendOtpEmail(email, "auth.otpEmailSubject", otp);

    return ApiResponse.ok(messageService.get("auth.otpSent"), null);
  }

  @Transactional
  public ApiResponse<AuthTokenResponseDto> verifyRegistrationOtp(
      AuthEmailVerifyOtpRequestDto payload) {
    String email = emailOtpService.normalizeEmail(payload.email());
    PendingEmailRegistration pending =
        emailOtpService
            .getPendingRegistration(email)
            .orElseThrow(
                () -> new BusinessException(messageService.get("auth.invalidOrExpiredOtp")));

    if (!pending.otp().equals(payload.otp())) {
      throw new BusinessException(messageService.get("auth.invalidOrExpiredOtp"));
    }

    if (userRepository.existsByEmailIgnoreCase(email)) {
      emailOtpService.deletePendingRegistration(email);
      throw new BusinessException(messageService.get("user.emailAlreadyExists"));
    }

    User savedUser =
        userRepository.save(
            authMapper.toEmailEntity(pending.email(), pending.encodedPassword(), pending.name()));
    emailOtpService.deletePendingRegistration(email);

    auditLogService.log(
        AuditEvent.builder()
            .userId(savedUser.getUuid())
            .actorType(ActorType.USER)
            .action(AuditAction.REGISTER)
            .module(AuditModule.AUTH)
            .entityType("USER")
            .entityId(savedUser.getUuid().toString())
            .newValue(authMapper.toProfileResponseDto(savedUser))
            .description("User registered via email")
            .build());

    return ApiResponse.created(
        messageService.get("auth.registerSuccessful"), issueTokens(savedUser.getUuid()));
  }

  public ApiResponse<Void> resendOtp(AuthEmailResendOtpRequestDto payload) {
    String email = emailOtpService.normalizeEmail(payload.email());
    switch (payload.purpose()) {
      case REGISTER -> {
        PendingEmailRegistration pending =
            emailOtpService
                .getPendingRegistration(email)
                .orElseThrow(
                    () ->
                        new BusinessException(
                            messageService.get("auth.registrationSessionExpired")));
        String otp = emailOtpService.generateOtp();
        emailOtpService.savePendingRegistration(
            pending.email(), pending.encodedPassword(), pending.name(), otp);
        sendOtpEmail(email, "auth.otpEmailSubject", otp);
      }
      case FORGOT_PASSWORD -> {
        User user = findEnabledUserByEmail(email);
        String otp = emailOtpService.generateOtp();
        emailOtpService.saveForgotPasswordOtp(user.getEmail(), otp);
        sendOtpEmail(user.getEmail(), "auth.forgotPasswordOtpEmailSubject", otp);
      }
    }

    return ApiResponse.ok(messageService.get("auth.otpResent"), null);
  }

  public ApiResponse<AuthTokenResponseDto> login(AuthEmailLoginRequestDto payload) {
    String email = emailOtpService.normalizeEmail(payload.email());
    User user = userRepository.findByEmailIgnoreCase(email).orElse(null);

    if (user == null || !hashService.verify(payload.password(), user.getPassword())) {
      auditLogService.logIndependent(
          AuditEvent.builder()
              .userId(user != null ? user.getUuid() : null)
              .actorType(ActorType.USER)
              .action(AuditAction.LOGIN_FAILED)
              .module(AuditModule.AUTH)
              .entityType("USER")
              .entityId(user != null ? user.getUuid().toString() : null)
              .description("User email login failed due to invalid credentials")
              .critical(false)
              .build());
      throw new BusinessException(messageService.get("login.incorrectEmailOrPassword"));
    }

    if (!user.isEnabled()) {
      auditLogService.logIndependent(
          AuditEvent.builder()
              .userId(user.getUuid())
              .actorType(ActorType.USER)
              .action(AuditAction.LOGIN_FAILED)
              .module(AuditModule.AUTH)
              .entityType("USER")
              .entityId(user.getUuid().toString())
              .description("User email login failed because account is disabled")
              .critical(false)
              .build());
      throw new BusinessException(messageService.get("login.accountDisabled"));
    }

    auditLogService.logIndependent(
        AuditEvent.builder()
            .userId(user.getUuid())
            .actorType(ActorType.USER)
            .action(AuditAction.LOGIN)
            .module(AuditModule.AUTH)
            .entityType("USER")
            .entityId(user.getUuid().toString())
            .description("User logged in via email")
            .critical(false)
            .build());

    return ApiResponse.ok(messageService.get("login.successful"), issueTokens(user.getUuid()));
  }

  public ApiResponse<Void> forgotPassword(AuthForgotPasswordRequestDto payload) {
    String email = emailOtpService.normalizeEmail(payload.email());
    User user = findEnabledUserByEmail(email);

    String otp = emailOtpService.generateOtp();
    emailOtpService.saveForgotPasswordOtp(user.getEmail(), otp);
    sendOtpEmail(user.getEmail(), "auth.forgotPasswordOtpEmailSubject", otp);

    return ApiResponse.ok(messageService.get("auth.otpSent"), null);
  }

  @Transactional
  public ApiResponse<Void> resetPassword(AuthResetPasswordRequestDto payload) {
    String email = emailOtpService.normalizeEmail(payload.email());
    String storedOtp =
        emailOtpService
            .getForgotPasswordOtp(email)
            .orElseThrow(
                () -> new BusinessException(messageService.get("auth.invalidOrExpiredOtp")));

    if (!storedOtp.equals(payload.otp())) {
      throw new BusinessException(messageService.get("auth.invalidOrExpiredOtp"));
    }

    User user = findEnabledUserByEmail(email);
    user.setPassword(hashService.hash(payload.newPassword()));
    userRepository.save(user);
    emailOtpService.deleteForgotPasswordOtp(email);

    auditLogService.log(
        AuditEvent.builder()
            .userId(user.getUuid())
            .actorType(ActorType.USER)
            .action(AuditAction.PASSWORD_CHANGE)
            .module(AuditModule.AUTH)
            .entityType("USER")
            .entityId(user.getUuid().toString())
            .description("User reset password via email OTP")
            .build());

    return ApiResponse.ok(messageService.get("auth.passwordResetSuccessful"), null);
  }

  private User findEnabledUserByEmail(String email) {
    User user =
        userRepository
            .findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResourceNotFoundException("user.notFound"));
    if (!user.isEnabled()) {
      throw new BusinessException(messageService.get("login.accountDisabled"));
    }
    return user;
  }

  private void sendOtpEmail(String email, String subjectKey, String otp) {
    emailService.sendEmail(
        email, messageService.get(subjectKey), messageService.get("auth.otpEmailBody", otp));
  }

  private AuthTokenResponseDto issueTokens(UUID userUuid) {
    String accessToken = jwtService.generateUserAccessToken(userUuid);
    String refreshToken = jwtService.generateUserRefreshToken(userUuid);
    return new AuthTokenResponseDto(
        accessToken, refreshToken, jwtService.getUserRefreshExpirationMs());
  }
}
