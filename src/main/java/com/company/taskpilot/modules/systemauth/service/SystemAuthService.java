package com.company.taskpilot.modules.systemauth.service;

import com.company.taskpilot.common.exceptions.BusinessException;
import com.company.taskpilot.common.exceptions.ResourceNotFoundException;
import com.company.taskpilot.common.libs.HashService;
import com.company.taskpilot.common.libs.JwtService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auditlog.dto.AuditEvent;
import com.company.taskpilot.modules.auditlog.enums.ActorType;
import com.company.taskpilot.modules.auditlog.enums.AuditAction;
import com.company.taskpilot.modules.auditlog.enums.AuditModule;
import com.company.taskpilot.modules.auditlog.service.AuditLogService;
import com.company.taskpilot.modules.systemauth.dto.SystemUserLoginRequestDto;
import com.company.taskpilot.modules.systemauth.dto.SystemUserLoginResponseDto;
import com.company.taskpilot.modules.systemauth.dto.SystemUserProfileResponseDto;
import com.company.taskpilot.modules.systemauth.dto.SystemUserRefreshRequestDto;
import com.company.taskpilot.modules.systemauth.mapper.SystemAuthMapper;
import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import com.company.taskpilot.modules.systemuser.repository.SystemUserRepository;
import io.jsonwebtoken.JwtException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SystemAuthService {
  private final JwtService jwtService;
  private final HashService hashService;
  private final SystemUserRepository systemUserRepository;
  private final SystemAuthMapper systemAuthMapper;
  private final MessageService messageService;
  private final AuditLogService auditLogService;

  public ApiResponse<SystemUserLoginResponseDto> systemAuthLogin(
      SystemUserLoginRequestDto payload) {
    SystemUser systemUser = systemUserRepository.findByUsername(payload.username()).orElse(null);
    if (systemUser == null || !hashService.verify(payload.password(), systemUser.getPassword())) {
      auditLogService.logIndependent(
          AuditEvent.builder()
              .userId(systemUser != null ? systemUser.getUuid() : null)
              .actorType(ActorType.SYSTEM)
              .action(AuditAction.LOGIN_FAILED)
              .module(AuditModule.SYSTEM_AUTH)
              .entityType("SYSTEM_USER")
              .entityId(systemUser != null ? systemUser.getUuid().toString() : null)
              .description("System user login failed due to invalid credentials")
              .critical(false)
              .build());
      throw new BusinessException("login.incorrectUsernameOrPassword");
    }

    if (!systemUser.isEnabled()) {
      auditLogService.logIndependent(
          AuditEvent.builder()
              .userId(systemUser.getUuid())
              .actorType(systemUser.isAdmin() ? ActorType.ADMIN : ActorType.SYSTEM)
              .action(AuditAction.LOGIN_FAILED)
              .module(AuditModule.SYSTEM_AUTH)
              .entityType("SYSTEM_USER")
              .entityId(systemUser.getUuid().toString())
              .description("System user login failed because account is disabled")
              .critical(false)
              .build());
      throw new BusinessException("login.accountDisabled");
    }

    auditLogService.logIndependent(
        AuditEvent.builder()
            .userId(systemUser.getUuid())
            .actorType(systemUser.isAdmin() ? ActorType.ADMIN : ActorType.SYSTEM)
            .action(AuditAction.LOGIN)
            .module(AuditModule.SYSTEM_AUTH)
            .entityType("SYSTEM_USER")
            .entityId(systemUser.getUuid().toString())
            .description("System user logged in successfully")
            .critical(false)
            .build());

    SystemUserLoginResponseDto response = issueTokens(systemUser.getUuid());
    return ApiResponse.created(messageService.get("login.successful"), response);
  }

  public ApiResponse<SystemUserLoginResponseDto> systemAuthRefresh(
      SystemUserRefreshRequestDto payload) {
    try {
      UUID uuid = jwtService.extractSystemRefreshUuid(payload.refreshToken());
      SystemUser systemUser =
          systemUserRepository
              .findByUuid(uuid)
              .filter(SystemUser::isEnabled)
              .orElseThrow(() -> new BusinessException("login.invalidRefreshToken"));

      if (!jwtService.isSystemRefreshTokenValid(payload.refreshToken(), uuid)) {
        throw new BusinessException("login.invalidRefreshToken");
      }

      auditLogService.logIndependent(
          AuditEvent.builder()
              .userId(systemUser.getUuid())
              .actorType(systemUser.isAdmin() ? ActorType.ADMIN : ActorType.SYSTEM)
              .action(AuditAction.TOKEN_REFRESH)
              .module(AuditModule.SYSTEM_AUTH)
              .entityType("SYSTEM_USER")
              .entityId(systemUser.getUuid().toString())
              .description("System user access token refreshed")
              .critical(false)
              .build());

      SystemUserLoginResponseDto response = issueTokens(systemUser.getUuid());

      return ApiResponse.ok(messageService.get("login.refreshSuccessful"), response);
    } catch (JwtException | IllegalArgumentException e) {
      throw new BusinessException("login.invalidRefreshToken");
    }
  }

  private SystemUserLoginResponseDto issueTokens(UUID uuid) {
    String accessToken = jwtService.generateSystemAccessToken(uuid);
    String refreshToken = jwtService.generateSystemRefreshToken(uuid);
    return new SystemUserLoginResponseDto(
        accessToken, refreshToken, jwtService.getSystemRefreshExpirationMs());
  }

  @Transactional(readOnly = true)
  public ApiResponse<SystemUserProfileResponseDto> getProfile(UUID uuid) {
    if (uuid == null) {
      throw new ResourceNotFoundException("systemUser.notFound");
    }

    SystemUser systemUser =
        systemUserRepository
            .findByUuid(uuid)
            .filter(SystemUser::isEnabled)
            .orElseThrow(() -> new ResourceNotFoundException("systemUser.notFound"));

    SystemUserProfileResponseDto response = systemAuthMapper.toProfileResponseDto(systemUser);
    return ApiResponse.ok(messageService.get("systemUser.profileFetched"), response);
  }
}
