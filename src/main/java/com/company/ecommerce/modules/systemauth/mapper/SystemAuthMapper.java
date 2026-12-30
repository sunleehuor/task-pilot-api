package com.company.ecommerce.modules.systemauth.mapper;

import com.company.ecommerce.modules.role.enums.SystemPermission;
import com.company.ecommerce.modules.systemauth.dto.SystemUserProfileResponseDto;
import com.company.ecommerce.modules.systemuser.entity.SystemUser;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SystemAuthMapper {

  public SystemUserProfileResponseDto toProfileResponseDto(SystemUser systemUser) {
    if (systemUser == null) {
      return null;
    }
    return new SystemUserProfileResponseDto(
        systemUser.getUuid(),
        systemUser.getUsername(),
        systemUser.isEnabled(),
        systemUser.isAdmin(),
        resolvePermissions(systemUser));
  }

  private List<String> resolvePermissions(SystemUser systemUser) {
    if (systemUser.isAdmin()) {
      return Arrays.stream(SystemPermission.values())
          .map(permission -> formatPermission(permission.getResource(), permission.getAction()))
          .sorted()
          .toList();
    }
    if (systemUser.getRole() == null || systemUser.getRole().getPermissions() == null) {
      return List.of();
    }
    return systemUser.getRole().getPermissions().stream()
        .map(permission -> formatPermission(permission.getResource(), permission.getAction()))
        .distinct()
        .sorted()
        .toList();
  }

  private static String formatPermission(String resource, String action) {
    return resource + ":" + action;
  }
}
