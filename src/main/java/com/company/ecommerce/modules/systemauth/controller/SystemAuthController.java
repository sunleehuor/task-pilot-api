package com.company.ecommerce.modules.systemauth.controller;

import com.company.ecommerce.common.annotations.security.Public;
import com.company.ecommerce.common.exceptions.BusinessException;
import com.company.ecommerce.common.libs.JwtService;
import com.company.ecommerce.common.responses.ApiErrorResponse;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.modules.systemauth.dto.SystemUserLoginRequestDto;
import com.company.ecommerce.modules.systemauth.dto.SystemUserLoginResponseDto;
import com.company.ecommerce.modules.systemauth.dto.SystemUserProfileResponseDto;
import com.company.ecommerce.modules.systemauth.dto.SystemUserRefreshRequestDto;
import com.company.ecommerce.modules.systemauth.service.SystemAuthService;
import com.company.ecommerce.modules.systemuser.entity.SystemUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system/auth")
@RequiredArgsConstructor
@Tag(name = "System Auth", description = "Authentication endpoints for system users")
public class SystemAuthController {
  public static final String ACCESS_TOKEN_COOKIE_NAME = "access_token";
  public static final String REFRESH_TOKEN_COOKIE_NAME = "refresh_token";

  private final SystemAuthService systemAuthService;
  private final JwtService jwtService;

  @Value("${system_user_jwt_from_server:false}")
  private boolean systemUserJwtFromServer;

  @Public
  @PostMapping("/login")
  @Operation(
      summary = "System user login",
      description =
          "Authenticates a system user with username and password and returns JWT tokens.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Login successful"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request payload or credentials",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<SystemUserLoginResponseDto> login(
      @Valid @RequestBody SystemUserLoginRequestDto payload, HttpServletResponse httpResponse) {
    ApiResponse<SystemUserLoginResponseDto> response =
        this.systemAuthService.systemAuthLogin(payload);
    return toCookieAwareResponse(response, httpResponse);
  }

  private ApiResponse<SystemUserLoginResponseDto> toCookieAwareResponse(
      ApiResponse<SystemUserLoginResponseDto> response, HttpServletResponse httpResponse) {
    if (!systemUserJwtFromServer || response.data() == null) {
      return response;
    }

    SystemUserLoginResponseDto data = response.data();
    addJwtCookie(
        httpResponse,
        ACCESS_TOKEN_COOKIE_NAME,
        data.accessToken(),
        jwtService.getSystemAccessExpirationMs());
    addJwtCookie(
        httpResponse,
        REFRESH_TOKEN_COOKIE_NAME,
        data.refreshToken(),
        jwtService.getSystemRefreshExpirationMs());

    return ApiResponse.of(
        response.status(),
        response.message(),
        new SystemUserLoginResponseDto(null, null, data.expiredIn(), true));
  }

  private void addJwtCookie(
      HttpServletResponse response, String name, String value, long maxAgeMs) {
    ResponseCookie cookie =
        ResponseCookie.from(name, value)
            .httpOnly(true)
            .secure(true)
            .sameSite("Lax")
            .path("/")
            .maxAge(Duration.ofMillis(maxAgeMs))
            .build();
    response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
  }

  @Public
  @PostMapping("/refresh")
  @Operation(
      summary = "System user refresh token",
      description =
          "Validates a system refresh token and issues new JWT access and refresh tokens.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Token refreshed successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid or expired refresh token",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<SystemUserLoginResponseDto> refresh(
      @RequestBody(required = false) SystemUserRefreshRequestDto payload,
      HttpServletRequest httpRequest,
      HttpServletResponse httpResponse) {
    try {
      String refreshToken = resolveRefreshToken(payload, httpRequest);
      if (refreshToken == null || refreshToken.isBlank()) {
        throw new BusinessException("validation.refreshToken.required");
      }

      ApiResponse<SystemUserLoginResponseDto> response =
          this.systemAuthService.systemAuthRefresh(new SystemUserRefreshRequestDto(refreshToken));
      return toCookieAwareResponse(response, httpResponse);
    } catch (RuntimeException ex) {
      clearJwtCookies(httpResponse);
      throw ex;
    }
  }

  private void clearJwtCookies(HttpServletResponse response) {
    if (!systemUserJwtFromServer) {
      return;
    }
    addJwtCookie(response, ACCESS_TOKEN_COOKIE_NAME, "", 0);
    addJwtCookie(response, REFRESH_TOKEN_COOKIE_NAME, "", 0);
  }

  private String resolveRefreshToken(
      SystemUserRefreshRequestDto payload, HttpServletRequest httpRequest) {
    if (systemUserJwtFromServer && httpRequest.getCookies() != null) {
      for (Cookie cookie : httpRequest.getCookies()) {
        if (REFRESH_TOKEN_COOKIE_NAME.equals(cookie.getName())
            && cookie.getValue() != null
            && !cookie.getValue().isBlank()) {
          return cookie.getValue();
        }
      }
    }
    return payload != null ? payload.refreshToken() : null;
  }

  @GetMapping("/me")
  @Operation(
      summary = "Get current system user profile",
      description = "Returns the authenticated system user's profile based on the JWT UUID.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "System user profile retrieved successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "401",
        description = "Unauthorized",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "System user not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<SystemUserProfileResponseDto> me(
      @AuthenticationPrincipal SystemUser currentUser) {
    return this.systemAuthService.getProfile(currentUser != null ? currentUser.getUuid() : null);
  }
}
