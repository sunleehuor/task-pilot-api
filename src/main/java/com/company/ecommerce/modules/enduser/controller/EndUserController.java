package com.company.ecommerce.modules.enduser.controller;

import com.company.ecommerce.common.responses.ApiErrorResponse;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.modules.enduser.dto.EndUserChangePasswordRequestDto;
import com.company.ecommerce.modules.enduser.dto.EndUserProfileResponseDto;
import com.company.ecommerce.modules.enduser.dto.EndUserUpdateProfileRequestDto;
import com.company.ecommerce.modules.enduser.service.EndUserService;
import com.company.ecommerce.modules.user.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/end-user")
@RequiredArgsConstructor
@Tag(name = "End User", description = "End user self-service endpoints")
public class EndUserController {

  private final EndUserService endUserService;

  @PatchMapping("/password")
  @Operation(
      summary = "Change end user password",
      description =
          "Changes the authenticated end user's password after verifying the old password.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Password changed successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request payload or incorrect old password",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "401",
        description = "Unauthorized",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "User not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<Void> changePassword(
      @AuthenticationPrincipal User currentUser,
      @Valid @RequestBody EndUserChangePasswordRequestDto payload) {
    return endUserService.changePassword(
        currentUser != null ? currentUser.getUuid() : null, payload);
  }

  @PutMapping("/profile")
  @Operation(
      summary = "Update end user profile",
      description = "Updates the authenticated end user's name and date of birth.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Profile updated successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request payload",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "401",
        description = "Unauthorized",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "User not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<EndUserProfileResponseDto> updateProfile(
      @AuthenticationPrincipal User currentUser,
      @Valid @RequestBody EndUserUpdateProfileRequestDto payload) {
    return endUserService.updateProfile(
        currentUser != null ? currentUser.getUuid() : null, payload);
  }
}
