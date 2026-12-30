package com.company.taskpilot.modules.systemuser.mapper;

import com.company.taskpilot.modules.role.entity.Role;
import com.company.taskpilot.modules.systemuser.dto.SystemUserResponseDto;
import com.company.taskpilot.modules.systemuser.dto.SystemUserRoleResponseDto;
import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import org.springframework.stereotype.Component;

@Component
public class SystemUserMapper {

  public SystemUserResponseDto toResponseDto(SystemUser systemUser) {
    if (systemUser == null) {
      return null;
    }
    return new SystemUserResponseDto(
        systemUser.getUuid(),
        systemUser.getUsername(),
        systemUser.isEnabled(),
        systemUser.isAdmin(),
        toRoleResponseDto(systemUser.getRole()),
        systemUser.getCreatedAt(),
        systemUser.getUpdatedAt());
  }

  private SystemUserRoleResponseDto toRoleResponseDto(Role role) {
    if (role == null) {
      return null;
    }
    return new SystemUserRoleResponseDto(role.getUuid(), role.getName());
  }
}
