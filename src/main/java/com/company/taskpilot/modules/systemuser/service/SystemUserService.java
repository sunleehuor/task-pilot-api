package com.company.taskpilot.modules.systemuser.service;

import com.company.taskpilot.common.exceptions.BusinessException;
import com.company.taskpilot.common.exceptions.ResourceNotFoundException;
import com.company.taskpilot.common.libs.HashService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auditlog.dto.AuditEvent;
import com.company.taskpilot.modules.auditlog.enums.AuditAction;
import com.company.taskpilot.modules.auditlog.enums.AuditModule;
import com.company.taskpilot.modules.auditlog.service.AuditLogService;
import com.company.taskpilot.modules.role.entity.Role;
import com.company.taskpilot.modules.role.repository.RoleRepository;
import com.company.taskpilot.modules.systemuser.dto.SystemUserChangePasswordRequestDto;
import com.company.taskpilot.modules.systemuser.dto.SystemUserCreateRequestDto;
import com.company.taskpilot.modules.systemuser.dto.SystemUserResponseDto;
import com.company.taskpilot.modules.systemuser.dto.SystemUserUpdateRequestDto;
import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import com.company.taskpilot.modules.systemuser.mapper.SystemUserMapper;
import com.company.taskpilot.modules.systemuser.repository.SystemUserRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SystemUserService {

  private final SystemUserRepository systemUserRepository;
  private final RoleRepository roleRepository;
  private final SystemUserMapper systemUserMapper;
  private final HashService hashService;
  private final MessageService messageService;
  private final AuditLogService auditLogService;

  @Transactional
  public ApiResponse<SystemUserResponseDto> createSystemUser(SystemUserCreateRequestDto payload) {
    String username = payload.username().trim();
    if (systemUserRepository.existsByUsernameIgnoreCase(username)) {
      throw new BusinessException("systemUser.usernameAlreadyExists");
    }

    Role role = findRoleByUuidOrThrow(payload.roleUuid());

    SystemUser systemUser = new SystemUser();
    systemUser.setUsername(username);
    systemUser.setPassword(hashService.hash(payload.password()));
    systemUser.setEnabled(true);
    systemUser.setAdmin(false);
    systemUser.setRole(role);

    SystemUser saved = systemUserRepository.save(systemUser);
    SystemUserResponseDto responseDto = systemUserMapper.toResponseDto(saved);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.CREATE)
            .module(AuditModule.SYSTEM_USER)
            .entityType("SYSTEM_USER")
            .entityId(saved.getUuid().toString())
            .newValue(responseDto)
            .description("System user created")
            .build());
    return ApiResponse.created(messageService.get("systemUser.created"), responseDto);
  }

  @Transactional(readOnly = true)
  public ApiResponse<List<SystemUserResponseDto>> listSystemUsers(Pageable pageable) {
    Page<SystemUserResponseDto> page =
        systemUserRepository.findAll(pageable).map(systemUserMapper::toResponseDto);
    return ApiResponse.fromPage(messageService.get("systemUser.listed"), page);
  }

  @Transactional(readOnly = true)
  public ApiResponse<SystemUserResponseDto> getSystemUserByUuid(UUID uuid) {
    SystemUser systemUser = findSystemUserWithRoleByUuidOrThrow(uuid);
    return ApiResponse.ok(
        messageService.get("systemUser.fetched"), systemUserMapper.toResponseDto(systemUser));
  }

  @Transactional
  public ApiResponse<SystemUserResponseDto> updateSystemUser(
      UUID uuid, SystemUserUpdateRequestDto payload) {
    SystemUser systemUser = findSystemUserWithRoleByUuidOrThrow(uuid);
    if (systemUser.isAdmin()) {
      throw new BusinessException("systemUser.cannotModifyAdmin");
    }

    String username = payload.username().trim();
    if (systemUserRepository.existsByUsernameIgnoreCaseAndUuidNot(username, uuid)) {
      throw new BusinessException("systemUser.usernameAlreadyExists");
    }

    Role role = findRoleByUuidOrThrow(payload.roleUuid());
    SystemUserResponseDto oldValue = systemUserMapper.toResponseDto(systemUser);
    systemUser.setUsername(username);
    systemUser.setRole(role);

    SystemUser saved = systemUserRepository.save(systemUser);
    SystemUserResponseDto newValue = systemUserMapper.toResponseDto(saved);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.UPDATE)
            .module(AuditModule.SYSTEM_USER)
            .entityType("SYSTEM_USER")
            .entityId(saved.getUuid().toString())
            .oldValue(oldValue)
            .newValue(newValue)
            .description("System user updated")
            .build());
    return ApiResponse.ok(messageService.get("systemUser.updated"), newValue);
  }

  @Transactional
  public ApiResponse<Void> changePassword(
      UUID uuid, SystemUserChangePasswordRequestDto payload, UUID actorUuid) {
    SystemUser systemUser = findSystemUserWithRoleByUuidOrThrow(uuid);
    if (systemUser.isAdmin() && (actorUuid == null || !systemUser.getUuid().equals(actorUuid))) {
      throw new BusinessException("systemUser.cannotModifyAdmin");
    }

    systemUser.setPassword(hashService.hash(payload.password()));
    systemUserRepository.save(systemUser);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.PASSWORD_CHANGE)
            .module(AuditModule.SYSTEM_USER)
            .entityType("SYSTEM_USER")
            .entityId(systemUser.getUuid().toString())
            .description("System user password changed")
            .build());
    return ApiResponse.ok(messageService.get("systemUser.passwordChanged"), null);
  }

  @Transactional
  public ApiResponse<SystemUserResponseDto> disableSystemUser(UUID uuid, UUID actorUuid) {
    SystemUser systemUser = findSystemUserWithRoleByUuidOrThrow(uuid);
    if (systemUser.isAdmin()) {
      throw new BusinessException("systemUser.cannotModifyAdmin");
    }
    if (actorUuid != null && systemUser.getUuid().equals(actorUuid)) {
      throw new BusinessException("systemUser.cannotDisableSelf");
    }

    boolean oldEnabled = systemUser.isEnabled();
    systemUser.setEnabled(false);
    SystemUser saved = systemUserRepository.save(systemUser);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.DISABLE)
            .module(AuditModule.SYSTEM_USER)
            .entityType("SYSTEM_USER")
            .entityId(saved.getUuid().toString())
            .oldValue(Map.of("enabled", oldEnabled))
            .newValue(Map.of("enabled", false))
            .description("System user disabled")
            .build());
    return ApiResponse.ok(
        messageService.get("systemUser.disabled"), systemUserMapper.toResponseDto(saved));
  }

  @Transactional
  public ApiResponse<SystemUserResponseDto> enableSystemUser(UUID uuid) {
    SystemUser systemUser = findSystemUserWithRoleByUuidOrThrow(uuid);
    if (systemUser.isAdmin()) {
      throw new BusinessException("systemUser.cannotModifyAdmin");
    }

    boolean oldEnabled = systemUser.isEnabled();
    systemUser.setEnabled(true);
    SystemUser saved = systemUserRepository.save(systemUser);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.ENABLE)
            .module(AuditModule.SYSTEM_USER)
            .entityType("SYSTEM_USER")
            .entityId(saved.getUuid().toString())
            .oldValue(Map.of("enabled", oldEnabled))
            .newValue(Map.of("enabled", true))
            .description("System user enabled")
            .build());
    return ApiResponse.ok(
        messageService.get("systemUser.enabled"), systemUserMapper.toResponseDto(saved));
  }

  @Transactional
  public ApiResponse<Void> deleteSystemUser(UUID uuid, UUID actorUuid) {
    SystemUser systemUser = findSystemUserWithRoleByUuidOrThrow(uuid);
    if (systemUser.isAdmin()) {
      throw new BusinessException("systemUser.cannotDeleteAdmin");
    }
    if (actorUuid != null && systemUser.getUuid().equals(actorUuid)) {
      throw new BusinessException("systemUser.cannotDeleteSelf");
    }

    SystemUserResponseDto oldValue = systemUserMapper.toResponseDto(systemUser);
    systemUserRepository.delete(systemUser);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.DELETE)
            .module(AuditModule.SYSTEM_USER)
            .entityType("SYSTEM_USER")
            .entityId(uuid.toString())
            .oldValue(oldValue)
            .description("System user deleted")
            .build());
    return ApiResponse.ok(messageService.get("systemUser.deleted"), null);
  }

  private SystemUser findSystemUserWithRoleByUuidOrThrow(UUID uuid) {
    return systemUserRepository
        .findWithRoleByUuid(uuid)
        .orElseThrow(() -> new ResourceNotFoundException("systemUser.notFound"));
  }

  private Role findRoleByUuidOrThrow(UUID roleUuid) {
    return roleRepository
        .findByUuid(roleUuid)
        .orElseThrow(() -> new ResourceNotFoundException("role.notFound"));
  }
}
