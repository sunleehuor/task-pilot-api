package com.company.taskpilot.modules.user.controller;

import com.company.taskpilot.common.responses.ApiErrorResponse;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.user.dto.UserChangePasswordRequestDto;
import com.company.taskpilot.modules.user.dto.UserCreateRequestDto;
import com.company.taskpilot.modules.user.dto.UserResponseDto;
import com.company.taskpilot.modules.user.dto.UserUpdateRequestDto;
import com.company.taskpilot.modules.user.service.UserService;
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
@RequestMapping("/api/v1/system/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "System operations for managing users")
public class UserController {

  private final UserService userService;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('User:WRITE')")
  @Operation(summary = "Create user", description = "Creates a new user account.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "201",
        description = "User created successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request payload or duplicate phone number",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<UserResponseDto> create(@Valid @RequestBody UserCreateRequestDto payload) {
    return userService.createUser(payload);
  }

  @PutMapping("/{uuid}")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('User:EDIT')")
  @Operation(
      summary = "Update user",
      description = "Updates a user's phone code, phone number, name, and date of birth.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "User updated successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request payload or duplicate phone number",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "User not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<UserResponseDto> update(
      @PathVariable UUID uuid, @Valid @RequestBody UserUpdateRequestDto payload) {
    return userService.updateUser(uuid, payload);
  }

  @PatchMapping("/{uuid}/password")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('User:EDIT')")
  @Operation(summary = "Change user password", description = "Updates a user's password.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Password changed successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid password payload",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "User not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<Void> changePassword(
      @PathVariable UUID uuid, @Valid @RequestBody UserChangePasswordRequestDto payload) {
    return userService.changePassword(uuid, payload);
  }

  @PatchMapping("/{uuid}/disable")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('User:EDIT')")
  @Operation(summary = "Disable user", description = "Disables a user account.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "User disabled successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "User not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<UserResponseDto> disable(@PathVariable UUID uuid) {
    return userService.disableUser(uuid);
  }

  @PatchMapping("/{uuid}/enable")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('User:EDIT')")
  @Operation(summary = "Enable user", description = "Enables a user account.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "User enabled successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "User not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<UserResponseDto> enable(@PathVariable UUID uuid) {
    return userService.enableUser(uuid);
  }

  @GetMapping
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('User:READ')")
  @Operation(summary = "List users", description = "Returns a paginated list of users.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Users retrieved successfully")
  })
  public ApiResponse<List<UserResponseDto>> list(
      @ParameterObject
          @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
          Pageable pageable) {
    return userService.listUsers(pageable);
  }

  @GetMapping("/{uuid}")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('User:READ')")
  @Operation(summary = "Get user by UUID", description = "Returns a single user by public UUID.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "User retrieved successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "User not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<UserResponseDto> getByUuid(@PathVariable UUID uuid) {
    return userService.getUserByUuid(uuid);
  }
}
