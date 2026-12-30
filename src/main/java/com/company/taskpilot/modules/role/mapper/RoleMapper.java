package com.company.taskpilot.modules.role.mapper;

import com.company.taskpilot.modules.role.dto.PermissionResponseDto;
import com.company.taskpilot.modules.role.dto.RoleResponseDto;
import com.company.taskpilot.modules.role.entity.Permission;
import com.company.taskpilot.modules.role.entity.Role;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RoleMapper {

  public PermissionResponseDto toPermissionResponseDto(Permission permission) {
    if (permission == null) {
      return null;
    }
    return new PermissionResponseDto(
        permission.getUuid(),
        permission.getResource(),
        permission.getAction(),
        permission.getCreatedAt(),
        permission.getUpdatedAt());
  }

  public RoleResponseDto toResponseDto(Role role) {
    if (role == null) {
      return null;
    }
    List<PermissionResponseDto> permissions =
        role.getPermissions().stream()
            .sorted(
                Comparator.comparing(Permission::getResource, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(Permission::getAction, String.CASE_INSENSITIVE_ORDER))
            .map(this::toPermissionResponseDto)
            .toList();
    return new RoleResponseDto(
        role.getUuid(),
        role.getName(),
        role.getDescription(),
        permissions,
        role.getCreatedAt(),
        role.getUpdatedAt());
  }
}
