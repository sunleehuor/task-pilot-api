package com.company.taskpilot.modules.auth.controller;

import com.company.taskpilot.common.annotations.security.Public;
import com.company.taskpilot.common.responses.ApiErrorResponse;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auth.dto.AuthLoginRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthProfileResponseDto;
import com.company.taskpilot.modules.auth.dto.AuthRefreshRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthRegisterRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthTokenResponseDto;
import com.company.taskpilot.modules.auth.service.AuthService;
import com.company.taskpilot.modules.user.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Authentication endpoints for users")
public class AuthController {

  private final AuthService authService;

  @Public
  @PostMapping("/login")
  @Operation(
      summary = "User login",
      description =
          "Authenticates a user with phone code, phone number, and password and returns JWT tokens.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Login successful"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request payload, credentials, or disabled account",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<AuthTokenResponseDto> login(@Valid @RequestBody AuthLoginRequestDto payload) {
    return authService.login(payload);
  }

  @Public
  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(
      summary = "User registration",
      description =
          "Registers a new user with phone code, phone number, and password and returns JWT tokens.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "201",
        description = "Registration successful"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request payload or phone number already exists",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<AuthTokenResponseDto> register(
      @Valid @RequestBody AuthRegisterRequestDto payload) {
    return authService.register(payload);
  }

  @Public
  @PostMapping("/refresh")
  @Operation(
      summary = "User refresh token",
      description = "Validates a user refresh token and issues new JWT access and refresh tokens.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Token refreshed successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid or expired refresh token",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<AuthTokenResponseDto> refresh(
      @Valid @RequestBody AuthRefreshRequestDto payload) {
    return authService.refresh(payload);
  }

  @GetMapping("/me")
  @Operation(
      summary = "Get current user profile",
      description = "Returns the authenticated user's profile based on the JWT UUID.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "User profile retrieved successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "401",
        description = "Unauthorized",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "User not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<AuthProfileResponseDto> me(@AuthenticationPrincipal User currentUser) {
    return authService.getProfile(currentUser != null ? currentUser.getUuid() : null);
  }
}
