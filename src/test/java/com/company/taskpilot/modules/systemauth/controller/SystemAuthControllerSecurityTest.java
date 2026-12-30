package com.company.taskpilot.modules.systemauth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.taskpilot.common.libs.JwtService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiErrorResponseWriter;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.configurations.SecurityConfig;
import com.company.taskpilot.modules.systemauth.dto.SystemUserLoginRequestDto;
import com.company.taskpilot.modules.systemauth.dto.SystemUserLoginResponseDto;
import com.company.taskpilot.modules.systemauth.dto.SystemUserProfileResponseDto;
import com.company.taskpilot.modules.systemauth.dto.SystemUserRefreshRequestDto;
import com.company.taskpilot.modules.systemauth.service.SystemAuthService;
import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import com.company.taskpilot.modules.systemuser.repository.SystemUserRepository;
import com.company.taskpilot.modules.user.entity.User;
import com.company.taskpilot.modules.user.repository.UserRepository;
import com.company.taskpilot.security.filters.JwtAuthenticationFilter;
import com.company.taskpilot.security.handlers.ApiAccessDeniedHandler;
import com.company.taskpilot.security.handlers.ApiAuthenticationEntryPoint;
import com.company.taskpilot.security.matchers.PublicEndpointRequestMatcher;
import java.util.List;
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

@WebMvcTest(controllers = SystemAuthController.class)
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
      "system_user_jwt_from_server=false",
      "jwt.system.access-secret=0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      "jwt.system.access-expiration-ms=60000",
      "jwt.system.refresh-secret=fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210",
      "jwt.system.refresh-expiration-ms=120000",
      "jwt.user.access-secret=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
      "jwt.user.access-expiration-ms=60000",
      "jwt.user.refresh-secret=bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
      "jwt.user.refresh-expiration-ms=120000"
    })
class SystemAuthControllerSecurityTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtService jwtService;

  @MockitoBean private SystemAuthService systemAuthService;
  @MockitoBean private SystemUserRepository systemUserRepository;
  @MockitoBean private UserRepository userRepository;
  @MockitoBean private MessageService messageService;

  @Test
  void me_withValidSystemAccessToken_returnsProfileWithoutPasswordOrId() throws Exception {
    UUID systemUserUuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setId(1L);
    systemUser.setUuid(systemUserUuid);
    systemUser.setUsername("superadmin");
    systemUser.setPassword("secret-hash");
    systemUser.setEnabled(true);
    when(systemUserRepository.findByUuid(systemUserUuid)).thenReturn(Optional.of(systemUser));

    SystemUserProfileResponseDto profileDto =
        new SystemUserProfileResponseDto(
            systemUserUuid, "superadmin", true, true, List.of("User:READ"));
    when(systemAuthService.getProfile(eq(systemUserUuid)))
        .thenReturn(ApiResponse.ok("System user profile retrieved successfully", profileDto));

    String token = jwtService.generateSystemAccessToken(systemUserUuid);

    mockMvc
        .perform(get("/api/v1/system/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.uuid").value(systemUserUuid.toString()))
        .andExpect(jsonPath("$.data.username").value("superadmin"))
        .andExpect(jsonPath("$.data.enabled").value(true))
        .andExpect(jsonPath("$.data.isAdmin").value(true))
        .andExpect(jsonPath("$.data.permissions[0]").value("User:READ"))
        .andExpect(jsonPath("$.data.password").doesNotExist())
        .andExpect(jsonPath("$.data.id").doesNotExist());
  }

  @Test
  void me_withoutToken_returnsUnauthorized() throws Exception {
    mockMvc.perform(get("/api/v1/system/auth/me")).andExpect(status().isUnauthorized());
  }

  @Test
  void me_withSystemRefreshToken_returnsUnauthorized() throws Exception {
    UUID systemUserUuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(systemUserUuid);
    systemUser.setUsername("superadmin");
    systemUser.setEnabled(true);
    when(systemUserRepository.findByUuid(systemUserUuid)).thenReturn(Optional.of(systemUser));

    String refreshToken = jwtService.generateSystemRefreshToken(systemUserUuid);

    mockMvc
        .perform(
            get("/api/v1/system/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + refreshToken))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void me_withUserAccessToken_returnsUnauthorized() throws Exception {
    UUID userUuid = UUID.randomUUID();
    User user = new User();
    user.setUuid(userUuid);
    user.setEnabled(true);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));

    String userAccessToken = jwtService.generateUserAccessToken(userUuid);

    mockMvc
        .perform(
            get("/api/v1/system/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + userAccessToken))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void me_whenSystemUserDisabled_returnsUnauthorized() throws Exception {
    UUID systemUserUuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(systemUserUuid);
    systemUser.setUsername("superadmin");
    systemUser.setEnabled(false);
    when(systemUserRepository.findByUuid(systemUserUuid)).thenReturn(Optional.of(systemUser));

    String token = jwtService.generateSystemAccessToken(systemUserUuid);

    mockMvc
        .perform(get("/api/v1/system/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void login_whenJwtFromServerDisabled_returnsTokensInBodyWithoutCookies() throws Exception {
    when(systemAuthService.systemAuthLogin(any(SystemUserLoginRequestDto.class)))
        .thenReturn(
            ApiResponse.created(
                "Login Successful",
                new SystemUserLoginResponseDto("sys-access", "sys-refresh", 120000L)));

    mockMvc
        .perform(
            post("/api/v1/system/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"superadmin\",\"password\":\"123456\"}"))
        .andExpect(status().isOk())
        .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.accessToken").value("sys-access"))
        .andExpect(jsonPath("$.data.refreshToken").value("sys-refresh"))
        .andExpect(jsonPath("$.data.expiredIn").value(120000L))
        .andExpect(jsonPath("$.data.system_user_jwt_from_server").doesNotExist());
  }

  @Test
  void refresh_whenJwtFromServerDisabled_returnsTokensInBodyWithoutCookies() throws Exception {
    when(systemAuthService.systemAuthRefresh(eq(new SystemUserRefreshRequestDto("old-refresh"))))
        .thenReturn(
            ApiResponse.ok(
                "Token refreshed successfully",
                new SystemUserLoginResponseDto("new-access", "new-refresh", 120000L)));

    mockMvc
        .perform(
            post("/api/v1/system/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"old-refresh\"}"))
        .andExpect(status().isOk())
        .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.accessToken").value("new-access"))
        .andExpect(jsonPath("$.data.refreshToken").value("new-refresh"))
        .andExpect(jsonPath("$.data.expiredIn").value(120000L))
        .andExpect(jsonPath("$.data.system_user_jwt_from_server").doesNotExist());
  }
}
