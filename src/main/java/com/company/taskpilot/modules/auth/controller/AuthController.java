package com.company.taskpilot.modules.auth.controller;

import com.company.taskpilot.common.annotations.security.Public;
import com.company.taskpilot.common.responses.ApiErrorResponse;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auth.dto.AuthEmailLoginRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthEmailRegisterRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthEmailResendOtpRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthEmailVerifyOtpRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthForgotPasswordRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthProfileResponseDto;
import com.company.taskpilot.modules.auth.dto.AuthRefreshRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthResetPasswordRequestDto;
import com.company.taskpilot.modules.auth.dto.AuthTokenResponseDto;
import com.company.taskpilot.modules.auth.service.AuthService;
import com.company.taskpilot.modules.auth.service.EmailAuthService;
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
  private final EmailAuthService emailAuthService;

  @Public
  @PostMapping("/email/register")
  @Operation(
      summary = "User email registration",
      description = "Initiates email registration and sends a 6-digit OTP valid for 60 seconds.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "OTP sent to email"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request payload or email already exists",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<Void> emailRegister(@Valid @RequestBody AuthEmailRegisterRequestDto payload) {
    return emailAuthService.register(payload);
  }

  @Public
  @PostMapping("/email/register/verify")
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(
      summary = "Verify email registration OTP",
      description = "Verifies the 6-digit OTP, creates the user account, and returns JWT tokens.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "201",
        description = "Registration successful"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid or expired OTP",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<AuthTokenResponseDto> verifyEmailRegisterOtp(
      @Valid @RequestBody AuthEmailVerifyOtpRequestDto payload) {
    return emailAuthService.verifyRegistrationOtp(payload);
  }

  @Public
  @PostMapping("/email/otp/resend")
  @Operation(
      summary = "Resend email OTP",
      description = "Generates and sends a new 6-digit OTP valid for 60 seconds.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "New OTP sent to email"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request or expired registration session",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<Void> resendEmailOtp(
      @Valid @RequestBody AuthEmailResendOtpRequestDto payload) {
    return emailAuthService.resendOtp(payload);
  }

  @Public
  @PostMapping("/email/login")
  @Operation(
      summary = "User email login",
      description = "Authenticates a user with email and password and returns JWT tokens.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Login successful"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid credentials or disabled account",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<AuthTokenResponseDto> emailLogin(
      @Valid @RequestBody AuthEmailLoginRequestDto payload) {
    return emailAuthService.login(payload);
  }

  @Public
  @PostMapping("/email/forgot-password")
  @Operation(
      summary = "Forgot password OTP",
      description = "Sends a 6-digit password reset OTP to the user's email, valid for 60 seconds.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "OTP sent to email"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "User not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<Void> forgotPassword(
      @Valid @RequestBody AuthForgotPasswordRequestDto payload) {
    return emailAuthService.forgotPassword(payload);
  }

  @Public
  @PostMapping("/email/reset-password")
  @Operation(
      summary = "Reset password with OTP",
      description = "Verifies the 6-digit OTP and updates the user's password.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Password reset successful"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid or expired OTP",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<Void> resetPassword(@Valid @RequestBody AuthResetPasswordRequestDto payload) {
    return emailAuthService.resetPassword(payload);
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
