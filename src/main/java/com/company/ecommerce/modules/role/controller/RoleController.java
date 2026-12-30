package com.company.ecommerce.modules.role.controller;

import com.company.ecommerce.common.responses.ApiErrorResponse;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.modules.role.dto.PermissionResponseDto;
import com.company.ecommerce.modules.role.dto.RoleAssignPermissionsRequestDto;
import com.company.ecommerce.modules.role.dto.RoleCreateRequestDto;
import com.company.ecommerce.modules.role.dto.RoleResponseDto;
import com.company.ecommerce.modules.role.dto.RoleUpdateRequestDto;
import com.company.ecommerce.modules.role.service.RoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system/roles")
@RequiredArgsConstructor
@Tag(name = "Roles", description = "System operations for managing roles and permissions")
public class RoleController {

  private final RoleService roleService;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('Role:WRITE')")
  @Operation(summary = "Create role", description = "Creates a new role.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "201",
        description = "Role created successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request payload or duplicate role name",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<RoleResponseDto> create(@Valid @RequestBody RoleCreateRequestDto payload) {
    return roleService.createRole(payload);
  }

  @GetMapping
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('Role:READ')")
  @Operation(summary = "List roles", description = "Retrieves a paginated list of roles.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Roles retrieved successfully")
  })
  public ApiResponse<List<RoleResponseDto>> list(
      @ParameterObject
          @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
          Pageable pageable) {
    return roleService.listRoles(pageable);
  }

  @GetMapping("/permissions")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('Permission:READ')")
  @Operation(
      summary = "List permissions",
      description = "Retrieves a paginated read-only list of system permissions.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Permissions retrieved successfully")
  })
  public ApiResponse<List<PermissionResponseDto>> listPermissions(
      @ParameterObject
          @PageableDefault(size = 50, sort = "resource", direction = Sort.Direction.ASC)
          Pageable pageable) {
    return roleService.listPermissions(pageable);
  }

  @GetMapping("/{uuid}")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('Role:READ')")
  @Operation(summary = "Get role", description = "Retrieves a role by its UUID.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Role retrieved successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "Role not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<RoleResponseDto> getByUuid(@PathVariable UUID uuid) {
    return roleService.getRoleByUuid(uuid);
  }

  @PutMapping("/{uuid}")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('Role:EDIT')")
  @Operation(summary = "Update role", description = "Updates a role's name and description.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Role updated successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request payload or duplicate role name",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "Role not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<RoleResponseDto> update(
      @PathVariable UUID uuid, @Valid @RequestBody RoleUpdateRequestDto payload) {
    return roleService.updateRole(uuid, payload);
  }

  @DeleteMapping("/{uuid}")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('Role:DELETE')")
  @Operation(
      summary = "Delete role",
      description = "Deletes a role and removes its role-permission associations.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Role deleted successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "Role not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<Void> delete(@PathVariable UUID uuid) {
    return roleService.deleteRole(uuid);
  }

  @PutMapping("/{uuid}/permissions")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('Role:ASSIGN_PERMISSION')")
  @Operation(
      summary = "Assign permissions to role",
      description = "Replaces the set of permissions assigned to a role.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Role permissions updated successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request payload",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "Role or permission not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<RoleResponseDto> assignPermissions(
      @PathVariable UUID uuid, @Valid @RequestBody RoleAssignPermissionsRequestDto payload) {
    return roleService.assignPermissions(uuid, payload);
  }
}
