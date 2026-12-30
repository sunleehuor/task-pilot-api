package com.company.taskpilot.modules.user.service;

import com.company.taskpilot.common.exceptions.BusinessException;
import com.company.taskpilot.common.exceptions.ResourceNotFoundException;
import com.company.taskpilot.common.libs.HashService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auditlog.dto.AuditEvent;
import com.company.taskpilot.modules.auditlog.enums.AuditAction;
import com.company.taskpilot.modules.auditlog.enums.AuditModule;
import com.company.taskpilot.modules.auditlog.service.AuditLogService;
import com.company.taskpilot.modules.user.dto.UserChangePasswordRequestDto;
import com.company.taskpilot.modules.user.dto.UserCreateRequestDto;
import com.company.taskpilot.modules.user.dto.UserResponseDto;
import com.company.taskpilot.modules.user.dto.UserUpdateRequestDto;
import com.company.taskpilot.modules.user.entity.User;
import com.company.taskpilot.modules.user.mapper.UserMapper;
import com.company.taskpilot.modules.user.repository.UserRepository;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

  private final UserRepository userRepository;
  private final UserMapper userMapper;
  private final HashService hashService;
  private final MessageService messageService;
  private final AuditLogService auditLogService;

  @Transactional
  public ApiResponse<UserResponseDto> createUser(UserCreateRequestDto payload) {
    String email = normalizeEmail(payload.email());
    if (userRepository.existsByEmailIgnoreCase(email)) {
      throw new BusinessException("user.emailAlreadyExists");
    }

    User user = new User();
    user.setEmail(email);
    user.setName(payload.name());
    user.setPassword(hashService.hash(payload.password()));
    user.setDob(payload.dob());
    user.setEnabled(true);

    User saved = userRepository.save(user);
    UserResponseDto responseDto = userMapper.toResponseDto(saved);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.CREATE)
            .module(AuditModule.USER)
            .entityType("USER")
            .entityId(saved.getUuid().toString())
            .newValue(responseDto)
            .description("User created")
            .build());
    return ApiResponse.created(messageService.get("user.created"), responseDto);
  }

  @Transactional
  public ApiResponse<UserResponseDto> updateUser(UUID uuid, UserUpdateRequestDto payload) {
    User user = findUserByUuidOrThrow(uuid);
    String email = normalizeEmail(payload.email());

    if (userRepository.existsByEmailIgnoreCaseAndUuidNot(email, uuid)) {
      throw new BusinessException("user.emailAlreadyExists");
    }

    UserResponseDto oldValue = userMapper.toResponseDto(user);
    user.setEmail(email);
    user.setName(payload.name());
    user.setDob(payload.dob());

    User saved = userRepository.save(user);
    UserResponseDto newValue = userMapper.toResponseDto(saved);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.UPDATE)
            .module(AuditModule.USER)
            .entityType("USER")
            .entityId(saved.getUuid().toString())
            .oldValue(oldValue)
            .newValue(newValue)
            .description("User updated")
            .build());
    return ApiResponse.ok(messageService.get("user.updated"), newValue);
  }

  @Transactional
  public ApiResponse<Void> changePassword(UUID uuid, UserChangePasswordRequestDto payload) {
    User user = findUserByUuidOrThrow(uuid);
    user.setPassword(hashService.hash(payload.password()));
    userRepository.save(user);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.PASSWORD_CHANGE)
            .module(AuditModule.USER)
            .entityType("USER")
            .entityId(user.getUuid().toString())
            .description("User password changed by administrator")
            .build());
    return ApiResponse.ok(messageService.get("user.passwordChanged"), null);
  }

  @Transactional
  public ApiResponse<UserResponseDto> disableUser(UUID uuid) {
    User user = findUserByUuidOrThrow(uuid);
    boolean oldEnabled = user.isEnabled();
    user.setEnabled(false);
    User saved = userRepository.save(user);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.DISABLE)
            .module(AuditModule.USER)
            .entityType("USER")
            .entityId(saved.getUuid().toString())
            .oldValue(Map.of("enabled", oldEnabled))
            .newValue(Map.of("enabled", false))
            .description("User disabled")
            .build());
    return ApiResponse.ok(messageService.get("user.disabled"), userMapper.toResponseDto(saved));
  }

  @Transactional
  public ApiResponse<UserResponseDto> enableUser(UUID uuid) {
    User user = findUserByUuidOrThrow(uuid);
    boolean oldEnabled = user.isEnabled();
    user.setEnabled(true);
    User saved = userRepository.save(user);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.ENABLE)
            .module(AuditModule.USER)
            .entityType("USER")
            .entityId(saved.getUuid().toString())
            .oldValue(Map.of("enabled", oldEnabled))
            .newValue(Map.of("enabled", true))
            .description("User enabled")
            .build());
    return ApiResponse.ok(messageService.get("user.enabled"), userMapper.toResponseDto(saved));
  }

  @Transactional(readOnly = true)
  public ApiResponse<List<UserResponseDto>> listUsers(Pageable pageable) {
    Page<UserResponseDto> page = userRepository.findAll(pageable).map(userMapper::toResponseDto);
    return ApiResponse.fromPage(messageService.get("user.listed"), page);
  }

  @Transactional(readOnly = true)
  public ApiResponse<UserResponseDto> getUserByUuid(UUID uuid) {
    User user = findUserByUuidOrThrow(uuid);
    return ApiResponse.ok(messageService.get("user.fetched"), userMapper.toResponseDto(user));
  }

  private User findUserByUuidOrThrow(UUID uuid) {
    return userRepository
        .findByUuid(uuid)
        .orElseThrow(() -> new ResourceNotFoundException("user.notFound"));
  }

  private String normalizeEmail(String email) {
    return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
  }
}
