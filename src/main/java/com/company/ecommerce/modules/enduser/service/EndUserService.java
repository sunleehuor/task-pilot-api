package com.company.ecommerce.modules.enduser.service;

import com.company.ecommerce.common.exceptions.BusinessException;
import com.company.ecommerce.common.exceptions.ResourceNotFoundException;
import com.company.ecommerce.common.libs.HashService;
import com.company.ecommerce.common.libs.MessageService;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.modules.auditlog.dto.AuditEvent;
import com.company.ecommerce.modules.auditlog.enums.AuditAction;
import com.company.ecommerce.modules.auditlog.enums.AuditModule;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import com.company.ecommerce.modules.enduser.dto.EndUserChangePasswordRequestDto;
import com.company.ecommerce.modules.enduser.dto.EndUserProfileResponseDto;
import com.company.ecommerce.modules.enduser.dto.EndUserUpdateProfileRequestDto;
import com.company.ecommerce.modules.enduser.mapper.EndUserMapper;
import com.company.ecommerce.modules.user.entity.User;
import com.company.ecommerce.modules.user.repository.UserRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EndUserService {

  private final UserRepository userRepository;
  private final HashService hashService;
  private final EndUserMapper endUserMapper;
  private final MessageService messageService;
  private final AuditLogService auditLogService;

  @Transactional
  public ApiResponse<Void> changePassword(UUID uuid, EndUserChangePasswordRequestDto payload) {
    User user = findEnabledUserByUuidOrThrow(uuid);

    if (!hashService.verify(payload.oldPassword(), user.getPassword())) {
      throw new BusinessException(messageService.get("auth.incorrectOldPassword"));
    }

    user.setPassword(hashService.hash(payload.newPassword()));
    userRepository.save(user);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.PASSWORD_CHANGE)
            .module(AuditModule.END_USER)
            .entityType("USER")
            .entityId(user.getUuid().toString())
            .description("End user changed password")
            .build());

    return ApiResponse.ok(messageService.get("user.passwordChanged"), null);
  }

  @Transactional
  public ApiResponse<EndUserProfileResponseDto> updateProfile(
      UUID uuid, EndUserUpdateProfileRequestDto payload) {
    User user = findEnabledUserByUuidOrThrow(uuid);

    EndUserProfileResponseDto oldValue = endUserMapper.toProfileResponseDto(user);
    user.setName(payload.name());
    user.setDob(payload.dob());
    User savedUser = userRepository.save(user);
    EndUserProfileResponseDto newValue = endUserMapper.toProfileResponseDto(savedUser);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.UPDATE)
            .module(AuditModule.END_USER)
            .entityType("USER")
            .entityId(savedUser.getUuid().toString())
            .oldValue(oldValue)
            .newValue(newValue)
            .description("End user updated profile")
            .build());

    return ApiResponse.ok(messageService.get("user.updated"), newValue);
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
}
