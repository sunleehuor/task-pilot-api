package com.company.ecommerce.modules.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.ecommerce.common.libs.JwtService;
import com.company.ecommerce.common.libs.MessageService;
import com.company.ecommerce.common.responses.ApiErrorResponseWriter;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.configurations.SecurityConfig;
import com.company.ecommerce.modules.auth.dto.AuthProfileResponseDto;
import com.company.ecommerce.modules.auth.dto.AuthTokenResponseDto;
import com.company.ecommerce.modules.auth.service.AuthService;
import com.company.ecommerce.modules.systemuser.entity.SystemUser;
import com.company.ecommerce.modules.systemuser.repository.SystemUserRepository;
import com.company.ecommerce.modules.user.entity.User;
import com.company.ecommerce.modules.user.repository.UserRepository;
import com.company.ecommerce.security.filters.JwtAuthenticationFilter;
import com.company.ecommerce.security.handlers.ApiAccessDeniedHandler;
import com.company.ecommerce.security.handlers.ApiAuthenticationEntryPoint;
import com.company.ecommerce.security.matchers.PublicEndpointRequestMatcher;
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
  @MockitoBean private SystemUserRepository systemUserRepository;
  @MockitoBean private UserRepository userRepository;
  @MockitoBean private MessageService messageService;

  @Test
  void login_withoutToken_isPublicAndReturnsOk() throws Exception {
    when(authService.login(any()))
        .thenReturn(
            ApiResponse.ok(
                "Login Successful", new AuthTokenResponseDto("access", "refresh", 604800000L)));

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "phoneCode": "855",
                      "phoneNumber": "12345678",
                      "password": "123456"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.accessToken").value("access"))
        .andExpect(jsonPath("$.data.refreshToken").value("refresh"))
        .andExpect(jsonPath("$.data.expiredIn").value(604800000));
  }

  @Test
  void register_withoutToken_isPublicAndReturnsCreated() throws Exception {
    when(authService.register(any()))
        .thenReturn(
            ApiResponse.created(
                "Registration successful",
                new AuthTokenResponseDto("access", "refresh", 604800000L)));

    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "phoneCode": "855",
                      "phoneNumber": "12345678",
                      "password": "123456"
                    }
                    """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.accessToken").value("access"))
        .andExpect(jsonPath("$.data.refreshToken").value("refresh"))
        .andExpect(jsonPath("$.data.expiredIn").value(604800000));
  }

  @Test
  void register_withShortName_returnsBadRequest() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "phoneCode": "855",
                      "phoneNumber": "12345678",
                      "password": "123456",
                      "name": "ab"
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  void register_withTooLongName_returnsBadRequest() throws Exception {
    String longName = "a".repeat(51);
    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "phoneCode": "855",
                      "phoneNumber": "12345678",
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
    user.setPhoneCode("855");
    user.setPhoneNumber("12345678");
    user.setPassword("secret-hash");
    user.setEnabled(true);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));

    AuthProfileResponseDto profileDto =
        new AuthProfileResponseDto(
            userUuid, "855", "12345678", "John Doe", null, true, Instant.now(), Instant.now());
    when(authService.getProfile(eq(userUuid)))
        .thenReturn(ApiResponse.ok("User profile retrieved successfully", profileDto));

    String token = jwtService.generateUserAccessToken(userUuid);

    mockMvc
        .perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.uuid").value(userUuid.toString()))
        .andExpect(jsonPath("$.data.phoneCode").value("855"))
        .andExpect(jsonPath("$.data.phoneNumber").value("12345678"))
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
}
