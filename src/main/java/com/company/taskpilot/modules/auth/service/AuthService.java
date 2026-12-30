package com.company.taskpilot.modules.auth.service;

import com.company.taskpilot.common.exceptions.BusinessException;
import com.company.taskpilot.common.exceptions.ResourceNotFoundException;
import com.company.taskpilot.common.libs.JwtService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auditlog.dto.AuditEvent;
import com.company.taskpilot.modules.auditlog.enums.ActorType;
import com.company.taskpilot.modules.auditlog.enums.AuditAction;
import com.company.taskpilot.modules.auditlog.enums.AuditModule;
import com.company.taskpilot.modules.auditlog.service.AuditLogService;
import com.company.taskpilot.modules.auth.dto.AuthProfileResponseDto;
import com.company.taskpilot.modules.auth.dto.AuthRefreshRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthTokenResponseDto;
import com.company.taskpilot.modules.auth.mapper.AuthMapper;
import com.company.taskpilot.modules.user.entity.User;
import com.company.taskpilot.modules.user.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

  private final JwtService jwtService;
  private final UserRepository userRepository;
  private final AuthMapper authMapper;
  private final MessageService messageService;
  private final AuditLogService auditLogService;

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
