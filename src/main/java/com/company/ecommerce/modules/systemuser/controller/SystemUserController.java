package com.company.ecommerce.modules.systemuser.controller;

import com.company.ecommerce.common.responses.ApiErrorResponse;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.modules.systemuser.dto.SystemUserChangePasswordRequestDto;
import com.company.ecommerce.modules.systemuser.dto.SystemUserCreateRequestDto;
import com.company.ecommerce.modules.systemuser.dto.SystemUserResponseDto;
import com.company.ecommerce.modules.systemuser.dto.SystemUserUpdateRequestDto;
import com.company.ecommerce.modules.systemuser.entity.SystemUser;
import com.company.ecommerce.modules.systemuser.service.SystemUserService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system/system-users")
@RequiredArgsConstructor
@Tag(name = "System Users", description = "System operations for managing system user accounts")
public class SystemUserController {

  private final SystemUserService systemUserService;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('System User:WRITE')")
  @Operation(
      summary = "Create system user",
      description = "Creates a new system user account with an assigned role.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "201",
        description = "System user created successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request payload or duplicate username",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "403",
        description = "Forbidden",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "Role not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<SystemUserResponseDto> create(
      @Valid @RequestBody SystemUserCreateRequestDto payload) {
    return systemUserService.createSystemUser(payload);
  }

  @GetMapping
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('System User:READ')")
  @Operation(
      summary = "List system users",
      description = "Retrieves a paginated list of system users.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "System users retrieved successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "403",
        description = "Forbidden",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<List<SystemUserResponseDto>> list(
      @ParameterObject
          @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
          Pageable pageable) {
    return systemUserService.listSystemUsers(pageable);
  }

  @GetMapping("/{uuid}")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('System User:READ')")
  @Operation(summary = "Get system user", description = "Retrieves a system user by UUID.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "System user retrieved successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "403",
        description = "Forbidden",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "System user not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<SystemUserResponseDto> getByUuid(@PathVariable UUID uuid) {
    return systemUserService.getSystemUserByUuid(uuid);
  }

  @PutMapping("/{uuid}")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('System User:EDIT')")
  @Operation(
      summary = "Update system user",
      description = "Updates a system user's username and assigned role.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "System user updated successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid payload, duplicate username, or protected admin account",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "403",
        description = "Forbidden",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "System user or role not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<SystemUserResponseDto> update(
      @PathVariable UUID uuid, @Valid @RequestBody SystemUserUpdateRequestDto payload) {
    return systemUserService.updateSystemUser(uuid, payload);
  }

  @PatchMapping("/{uuid}/password")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('System User:EDIT')")
  @Operation(
      summary = "Change system user password",
      description = "Updates a system user's password.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Password changed successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid password payload or protected admin account",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "403",
        description = "Forbidden",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "System user not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<Void> changePassword(
      @PathVariable UUID uuid,
      @Valid @RequestBody SystemUserChangePasswordRequestDto payload,
      @AuthenticationPrincipal SystemUser currentUser) {
    UUID actorUuid = currentUser != null ? currentUser.getUuid() : null;
    return systemUserService.changePassword(uuid, payload, actorUuid);
  }

  @PatchMapping("/{uuid}/disable")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('System User:EDIT')")
  @Operation(summary = "Disable system user", description = "Disables a system user account.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "System user disabled successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Cannot disable self or protected admin account",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "403",
        description = "Forbidden",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "System user not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<SystemUserResponseDto> disable(
      @PathVariable UUID uuid, @AuthenticationPrincipal SystemUser currentUser) {
    UUID actorUuid = currentUser != null ? currentUser.getUuid() : null;
    return systemUserService.disableSystemUser(uuid, actorUuid);
  }

  @PatchMapping("/{uuid}/enable")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('System User:EDIT')")
  @Operation(summary = "Enable system user", description = "Enables a system user account.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "System user enabled successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Protected admin account",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "403",
        description = "Forbidden",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "System user not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<SystemUserResponseDto> enable(@PathVariable UUID uuid) {
    return systemUserService.enableSystemUser(uuid);
  }

  @DeleteMapping("/{uuid}")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('System User:DELETE')")
  @Operation(summary = "Delete system user", description = "Deletes a system user account.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "System user deleted successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Cannot delete self or protected admin account",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "403",
        description = "Forbidden",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "System user not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<Void> delete(
      @PathVariable UUID uuid, @AuthenticationPrincipal SystemUser currentUser) {
    UUID actorUuid = currentUser != null ? currentUser.getUuid() : null;
    return systemUserService.deleteSystemUser(uuid, actorUuid);
  }
}
