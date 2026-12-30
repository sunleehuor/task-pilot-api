package com.company.taskpilot.modules.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.taskpilot.common.libs.JwtService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiErrorResponseWriter;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.configurations.SecurityConfig;
import com.company.taskpilot.modules.auth.dto.AuthProfileResponseDto;
import com.company.taskpilot.modules.auth.dto.AuthTokenResponseDto;
import com.company.taskpilot.modules.auth.service.AuthService;
import com.company.taskpilot.modules.auth.service.EmailAuthService;
import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import com.company.taskpilot.modules.systemuser.repository.SystemUserRepository;
import com.company.taskpilot.modules.user.entity.User;
import com.company.taskpilot.modules.user.repository.UserRepository;
import com.company.taskpilot.security.filters.JwtAuthenticationFilter;
import com.company.taskpilot.security.handlers.ApiAccessDeniedHandler;
import com.company.taskpilot.security.handlers.ApiAuthenticationEntryPoint;
import com.company.taskpilot.security.matchers.PublicEndpointRequestMatcher;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AuthController.class)
@Import({
  SecurityConfig.class,
  PublicEndpointRequestMatcher.class,
  JwtAuthenticationFilter.class,
  JwtService.class,
  ApiAuthenticationEntryPoint.class,
  ApiAccessDeniedHandler.class,
  ApiErrorResponseWriter.class
})
@TestPropertySource(
    properties = {
      "jwt.system.access-secret=0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      "jwt.system.access-expiration-ms=60000",
      "jwt.system.refresh-secret=fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210",
      "jwt.system.refresh-expiration-ms=120000",
      "jwt.user.access-secret=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
      "jwt.user.access-expiration-ms=60000",
      "jwt.user.refresh-secret=bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
      "jwt.user.refresh-expiration-ms=120000"
    })
class AuthControllerSecurityTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtService jwtService;

  @MockitoBean private AuthService authService;
  @MockitoBean private EmailAuthService emailAuthService;
  @MockitoBean private SystemUserRepository systemUserRepository;
  @MockitoBean private UserRepository userRepository;
  @MockitoBean private MessageService messageService;

  @Test
  void emailRegister_withShortName_returnsBadRequest() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/auth/email/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "user@example.com",
                      "password": "123456",
                      "name": "ab"
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  void emailRegister_withTooLongName_returnsBadRequest() throws Exception {
    String longName = "a".repeat(51);
    mockMvc
        .perform(
            post("/api/v1/auth/email/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "user@example.com",
                      "password": "123456",
                      "name": "%s"
                    }
                    """
                        .formatted(longName)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void refresh_withoutToken_isPublicAndReturnsOk() throws Exception {
    when(authService.refresh(any()))
        .thenReturn(
            ApiResponse.ok(
                "Token refreshed successfully",
                new AuthTokenResponseDto("new-access", "new-refresh", 604800000L)));

    mockMvc
        .perform(
            post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "refreshToken": "some-refresh-token"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.accessToken").value("new-access"))
        .andExpect(jsonPath("$.data.expiredIn").value(604800000));
  }

  @Test
  void me_withValidUserAccessToken_returnsProfileWithoutPasswordOrId() throws Exception {
    UUID userUuid = UUID.randomUUID();
    User user = new User();
    user.setId(1L);
    user.setUuid(userUuid);
    user.setEmail("john@example.com");
    user.setPassword("secret-hash");
    user.setEnabled(true);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));

    AuthProfileResponseDto profileDto =
        new AuthProfileResponseDto(
            userUuid, "john@example.com", "John Doe", null, true, Instant.now(), Instant.now());
    when(authService.getProfile(eq(userUuid)))
        .thenReturn(ApiResponse.ok("User profile retrieved successfully", profileDto));

    String token = jwtService.generateUserAccessToken(userUuid);

    mockMvc
        .perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.uuid").value(userUuid.toString()))
        .andExpect(jsonPath("$.data.email").value("john@example.com"))
        .andExpect(jsonPath("$.data.enabled").value(true))
        .andExpect(jsonPath("$.data.password").doesNotExist())
        .andExpect(jsonPath("$.data.id").doesNotExist());
  }

  @Test
  void me_withoutToken_returnsUnauthorized() throws Exception {
    mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
  }

  @Test
  void me_withUserRefreshToken_returnsUnauthorized() throws Exception {
    UUID userUuid = UUID.randomUUID();
    User user = new User();
    user.setUuid(userUuid);
    user.setEnabled(true);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));

    String refreshToken = jwtService.generateUserRefreshToken(userUuid);

    mockMvc
        .perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + refreshToken))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void me_withSystemAccessToken_returnsUnauthorized() throws Exception {
    UUID systemUserUuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(systemUserUuid);
    systemUser.setUsername("superadmin");
    systemUser.setEnabled(true);
    when(systemUserRepository.findByUuid(systemUserUuid)).thenReturn(Optional.of(systemUser));

    String systemAccessToken = jwtService.generateSystemAccessToken(systemUserUuid);

    mockMvc
        .perform(
            get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + systemAccessToken))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void me_whenUserDisabled_returnsUnauthorized() throws Exception {
    UUID userUuid = UUID.randomUUID();
    User user = new User();
    user.setUuid(userUuid);
    user.setEnabled(false);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));

    String token = jwtService.generateUserAccessToken(userUuid);

    mockMvc
        .perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void emailAuthEndpoints_withoutToken_arePublic() throws Exception {
    when(emailAuthService.register(any()))
        .thenReturn(ApiResponse.ok("OTP has been sent to your email", null));
    when(emailAuthService.verifyRegistrationOtp(any()))
        .thenReturn(
            ApiResponse.created(
                "Registration successful",
                new AuthTokenResponseDto("access", "refresh", 604800000L)));
    when(emailAuthService.resendOtp(any()))
        .thenReturn(ApiResponse.ok("A new OTP has been sent to your email", null));
    when(emailAuthService.login(any()))
        .thenReturn(
            ApiResponse.ok(
                "Login Successful", new AuthTokenResponseDto("access", "refresh", 604800000L)));
    when(emailAuthService.forgotPassword(any()))
        .thenReturn(ApiResponse.ok("OTP has been sent to your email", null));
    when(emailAuthService.resetPassword(any()))
        .thenReturn(ApiResponse.ok("Password reset successful", null));

    mockMvc
        .perform(
            post("/api/v1/auth/email/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "user@example.com",
                      "password": "123456",
                      "name": "John Doe"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));

    mockMvc
        .perform(
            post("/api/v1/auth/email/register/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "user@example.com",
                      "otp": "123456"
                    }
                    """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.accessToken").value("access"));

    mockMvc
        .perform(
            post("/api/v1/auth/email/otp/resend")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "user@example.com",
                      "purpose": "REGISTER"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));

    mockMvc
        .perform(
            post("/api/v1/auth/email/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "user@example.com",
                      "password": "123456"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.accessToken").value("access"));

    mockMvc
        .perform(
            post("/api/v1/auth/email/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "user@example.com"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));

    mockMvc
        .perform(
            post("/api/v1/auth/email/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "user@example.com",
                      "otp": "123456",
                      "newPassword": "newpassword123"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));
  }
}
