package com.company.ecommerce.modules.auth.service;

import com.company.ecommerce.common.exceptions.BusinessException;
import com.company.ecommerce.common.exceptions.ResourceNotFoundException;
import com.company.ecommerce.common.libs.HashService;
import com.company.ecommerce.common.libs.JwtService;
import com.company.ecommerce.common.libs.MessageService;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.modules.auditlog.dto.AuditEvent;
import com.company.ecommerce.modules.auditlog.enums.ActorType;
import com.company.ecommerce.modules.auditlog.enums.AuditAction;
import com.company.ecommerce.modules.auditlog.enums.AuditModule;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import com.company.ecommerce.modules.auth.dto.AuthLoginRequestDto;
import com.company.ecommerce.modules.auth.dto.AuthProfileResponseDto;
import com.company.ecommerce.modules.auth.dto.AuthRefreshRequestDto;
import com.company.ecommerce.modules.auth.dto.AuthRegisterRequestDto;
import com.company.ecommerce.modules.auth.dto.AuthTokenResponseDto;
import com.company.ecommerce.modules.auth.mapper.AuthMapper;
import com.company.ecommerce.modules.user.entity.User;
import com.company.ecommerce.modules.user.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

  private final JwtService jwtService;
  private final HashService hashService;
  private final UserRepository userRepository;
  private final AuthMapper authMapper;
  private final MessageService messageService;
  private final AuditLogService auditLogService;

  public ApiResponse<AuthTokenResponseDto> login(AuthLoginRequestDto payload) {
    User user =
        userRepository
            .findByPhoneCodeAndPhoneNumber(payload.phoneCode(), payload.phoneNumber())
            .orElse(null);

    if (user == null || !hashService.verify(payload.password(), user.getPassword())) {
      auditLogService.logIndependent(
          AuditEvent.builder()
              .userId(user != null ? user.getUuid() : null)
              .actorType(ActorType.USER)
              .action(AuditAction.LOGIN_FAILED)
              .module(AuditModule.AUTH)
              .entityType("USER")
              .entityId(user != null ? user.getUuid().toString() : null)
              .description("User login failed due to invalid credentials")
              .critical(false)
              .build());
      throw new BusinessException(messageService.get("login.incorrectPhoneOrPassword"));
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
              .description("User login failed because account is disabled")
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
            .description("User logged in successfully")
            .critical(false)
            .build());

    return ApiResponse.ok(messageService.get("login.successful"), issueTokens(user.getUuid()));
  }

  @Transactional
  public ApiResponse<AuthTokenResponseDto> register(AuthRegisterRequestDto payload) {
    if (userRepository.existsByPhoneCodeAndPhoneNumber(
        payload.phoneCode(), payload.phoneNumber())) {
      throw new BusinessException(messageService.get("user.phoneAlreadyExists"));
    }

    User user = authMapper.toEntity(payload, hashService.hash(payload.password()));
    User savedUser = userRepository.save(user);

    auditLogService.log(
        AuditEvent.builder()
            .userId(savedUser.getUuid())
            .actorType(ActorType.USER)
            .action(AuditAction.REGISTER)
            .module(AuditModule.AUTH)
            .entityType("USER")
            .entityId(savedUser.getUuid().toString())
            .newValue(authMapper.toProfileResponseDto(savedUser))
            .description("User registered")
            .build());

    return ApiResponse.created(
        messageService.get("auth.registerSuccessful"), issueTokens(savedUser.getUuid()));
  }

  public ApiResponse<AuthTokenResponseDto> refresh(AuthRefreshRequestDto payload) {
    try {
      UUID uuid = jwtService.extractUserRefreshUuid(payload.refreshToken());
      User user =
          userRepository
              .findByUuid(uuid)
              .filter(User::isEnabled)
              .orElseThrow(
                  () -> new BusinessException(messageService.get("login.invalidRefreshToken")));

      if (!jwtService.isUserRefreshTokenValid(payload.refreshToken(), uuid)) {
        throw new BusinessException(messageService.get("login.invalidRefreshToken"));
      }

      auditLogService.logIndependent(
          AuditEvent.builder()
              .userId(user.getUuid())
              .actorType(ActorType.USER)
              .action(AuditAction.TOKEN_REFRESH)
              .module(AuditModule.AUTH)
              .entityType("USER")
              .entityId(user.getUuid().toString())
              .description("User access token refreshed")
              .critical(false)
              .build());

      return ApiResponse.ok(
          messageService.get("login.refreshSuccessful"), issueTokens(user.getUuid()));
    } catch (JwtException | IllegalArgumentException e) {
      throw new BusinessException(messageService.get("login.invalidRefreshToken"));
    }
  }

  @Transactional(readOnly = true)
  public ApiResponse<AuthProfileResponseDto> getProfile(UUID uuid) {
    User user = findEnabledUserByUuidOrThrow(uuid);

    return ApiResponse.ok(
        messageService.get("user.profileFetched"), authMapper.toProfileResponseDto(user));
  }

  private User findEnabledUserByUuidOrThrow(UUID uuid) {
    if (uuid == null) {
      throw new ResourceNotFoundException(messageService.get("user.notFound"));
    }

    return userRepository
        .findByUuid(uuid)
        .filter(User::isEnabled)
        .orElseThrow(() -> new ResourceNotFoundException(messageService.get("user.notFound")));
  }

  private AuthTokenResponseDto issueTokens(UUID userUuid) {
    String accessToken = jwtService.generateUserAccessToken(userUuid);
    String refreshToken = jwtService.generateUserRefreshToken(userUuid);
    return new AuthTokenResponseDto(
        accessToken, refreshToken, jwtService.getUserRefreshExpirationMs());
  }
}
