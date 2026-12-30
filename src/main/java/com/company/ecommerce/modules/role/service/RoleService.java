package com.company.ecommerce.modules.role.service;

import com.company.ecommerce.common.exceptions.BusinessException;
import com.company.ecommerce.common.exceptions.ResourceNotFoundException;
import com.company.ecommerce.common.libs.MessageService;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.modules.auditlog.dto.AuditEvent;
import com.company.ecommerce.modules.auditlog.enums.AuditAction;
import com.company.ecommerce.modules.auditlog.enums.AuditModule;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import com.company.ecommerce.modules.role.dto.PermissionResponseDto;
import com.company.ecommerce.modules.role.dto.RoleAssignPermissionsRequestDto;
import com.company.ecommerce.modules.role.dto.RoleCreateRequestDto;
import com.company.ecommerce.modules.role.dto.RoleResponseDto;
import com.company.ecommerce.modules.role.dto.RoleUpdateRequestDto;
import com.company.ecommerce.modules.role.entity.Permission;
import com.company.ecommerce.modules.role.entity.Role;
import com.company.ecommerce.modules.role.mapper.RoleMapper;
import com.company.ecommerce.modules.role.repository.PermissionRepository;
import com.company.ecommerce.modules.role.repository.RoleRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RoleService {

  private final RoleRepository roleRepository;
  private final PermissionRepository permissionRepository;
  private final RoleMapper roleMapper;
  private final MessageService messageService;
  private final AuditLogService auditLogService;

  @Transactional
  public ApiResponse<RoleResponseDto> createRole(RoleCreateRequestDto payload) {
    String name = payload.name().trim();
    if (roleRepository.existsByNameIgnoreCase(name)) {
      throw new BusinessException("role.nameAlreadyExists");
    }

    Role role = new Role();
    role.setName(name);
    role.setDescription(trimToNull(payload.description()));

    Role saved = roleRepository.save(role);
    RoleResponseDto responseDto = roleMapper.toResponseDto(saved);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.CREATE)
            .module(AuditModule.ROLE)
            .entityType("ROLE")
            .entityId(saved.getUuid().toString())
            .newValue(responseDto)
            .description("Role created")
            .build());
    return ApiResponse.created(messageService.get("role.created"), responseDto);
  }

  @Transactional
  public ApiResponse<RoleResponseDto> updateRole(UUID uuid, RoleUpdateRequestDto payload) {
    Role role = findRoleWithPermissionsByUuidOrThrow(uuid);
    String name = payload.name().trim();

    if (roleRepository.existsByNameIgnoreCaseAndUuidNot(name, uuid)) {
      throw new BusinessException("role.nameAlreadyExists");
    }

    RoleResponseDto oldValue = roleMapper.toResponseDto(role);
    role.setName(name);
    role.setDescription(trimToNull(payload.description()));

    Role saved = roleRepository.save(role);
    RoleResponseDto newValue = roleMapper.toResponseDto(saved);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.UPDATE)
            .module(AuditModule.ROLE)
            .entityType("ROLE")
            .entityId(saved.getUuid().toString())
            .oldValue(oldValue)
            .newValue(newValue)
            .description("Role updated")
            .build());
    return ApiResponse.ok(messageService.get("role.updated"), newValue);
  }

  @Transactional(readOnly = true)
  public ApiResponse<List<RoleResponseDto>> listRoles(Pageable pageable) {
    Page<RoleResponseDto> page = roleRepository.findAll(pageable).map(roleMapper::toResponseDto);
    return ApiResponse.fromPage(messageService.get("role.listed"), page);
  }

  @Transactional(readOnly = true)
  public ApiResponse<RoleResponseDto> getRoleByUuid(UUID uuid) {
    Role role = findRoleWithPermissionsByUuidOrThrow(uuid);
    return ApiResponse.ok(messageService.get("role.fetched"), roleMapper.toResponseDto(role));
  }

  @Transactional
  public ApiResponse<Void> deleteRole(UUID uuid) {
    Role role = findRoleWithPermissionsByUuidOrThrow(uuid);
    RoleResponseDto oldValue = roleMapper.toResponseDto(role);
    role.getPermissions().clear();
    roleRepository.delete(role);
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.DELETE)
            .module(AuditModule.ROLE)
            .entityType("ROLE")
            .entityId(uuid.toString())
            .oldValue(oldValue)
            .description("Role deleted")
            .build());
    return ApiResponse.ok(messageService.get("role.deleted"), null);
  }

  @Transactional
  public ApiResponse<RoleResponseDto> assignPermissions(
      UUID uuid, RoleAssignPermissionsRequestDto payload) {
    Role role = findRoleWithPermissionsByUuidOrThrow(uuid);
    List<String> oldPermissions =
        role.getPermissions().stream()
            .map(p -> p.getResource() + ":" + p.getAction())
            .sorted()
            .toList();

    Set<UUID> uniquePermissionUuids = new LinkedHashSet<>(payload.permissionUuids());
    List<Permission> permissions =
        uniquePermissionUuids.isEmpty()
            ? List.of()
            : permissionRepository.findAllByUuidIn(uniquePermissionUuids);

    if (permissions.size() != uniquePermissionUuids.size()) {
      throw new ResourceNotFoundException("permission.notFound");
    }

    role.getPermissions().clear();
    role.getPermissions().addAll(permissions);

    Role saved = roleRepository.save(role);
    List<String> newPermissions =
        saved.getPermissions().stream()
            .map(p -> p.getResource() + ":" + p.getAction())
            .sorted()
            .toList();
    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.ASSIGN_PERMISSIONS)
            .module(AuditModule.ROLE)
            .entityType("ROLE")
            .entityId(saved.getUuid().toString())
            .oldValue(Map.of("permissions", oldPermissions))
            .newValue(Map.of("permissions", newPermissions))
            .description("Role permissions updated")
            .build());
    return ApiResponse.ok(
        messageService.get("role.permissionsAssigned"), roleMapper.toResponseDto(saved));
  }

  @Transactional(readOnly = true)
  public ApiResponse<List<PermissionResponseDto>> listPermissions(Pageable pageable) {
    Page<PermissionResponseDto> page =
        permissionRepository.findAll(pageable).map(roleMapper::toPermissionResponseDto);
    return ApiResponse.fromPage(messageService.get("permission.listed"), page);
  }

  private Role findRoleWithPermissionsByUuidOrThrow(UUID uuid) {
    return roleRepository
        .findWithPermissionsByUuid(uuid)
        .orElseThrow(() -> new ResourceNotFoundException("role.notFound"));
  }

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
