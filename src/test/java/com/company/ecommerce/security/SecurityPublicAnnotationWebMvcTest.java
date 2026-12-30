package com.company.ecommerce.security;

import static org.mockito.ArgumentMatchers.any;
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
import com.company.ecommerce.modules.systemauth.controller.SystemAuthController;
import com.company.ecommerce.modules.systemauth.dto.SystemUserLoginResponseDto;
import com.company.ecommerce.modules.systemauth.service.SystemAuthService;
import com.company.ecommerce.modules.systemuser.entity.SystemUser;
import com.company.ecommerce.modules.systemuser.repository.SystemUserRepository;
import com.company.ecommerce.modules.user.controller.UserController;
import com.company.ecommerce.modules.user.repository.UserRepository;
import com.company.ecommerce.modules.user.service.UserService;
import com.company.ecommerce.security.filters.JwtAuthenticationFilter;
import com.company.ecommerce.security.handlers.ApiAccessDeniedHandler;
import com.company.ecommerce.security.handlers.ApiAuthenticationEntryPoint;
import com.company.ecommerce.security.matchers.PublicEndpointRequestMatcher;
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

@WebMvcTest(controllers = {SystemAuthController.class, UserController.class})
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
class SecurityPublicAnnotationWebMvcTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtService jwtService;

  @MockitoBean private SystemAuthService systemAuthService;
  @MockitoBean private UserService userService;
  @MockitoBean private SystemUserRepository systemUserRepository;
  @MockitoBean private UserRepository userRepository;
  @MockitoBean private MessageService messageService;

  @Test
  void publicLoginEndpoint_isAccessibleWithoutAuthentication() throws Exception {
    when(systemAuthService.systemAuthLogin(any()))
        .thenReturn(
            ApiResponse.created(
                "Login Successful",
                new SystemUserLoginResponseDto("access", "refresh", 604800000L)));

    mockMvc
        .perform(
            post("/api/v1/system/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"superadmin\",\"password\":\"123456\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.expiredIn").value(604800000));
  }

  @Test
  void publicRefreshEndpoint_isAccessibleWithoutAuthentication() throws Exception {
    when(systemAuthService.systemAuthRefresh(any()))
        .thenReturn(
            ApiResponse.ok(
                "Token refreshed successfully",
                new SystemUserLoginResponseDto("new-access", "new-refresh", 604800000L)));

    mockMvc
        .perform(
            post("/api/v1/system/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"some-refresh-token\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.expiredIn").value(604800000));
  }

  @Test
  void protectedUsersEndpoint_requiresAuthentication() throws Exception {
    mockMvc.perform(get("/api/v1/system/users")).andExpect(status().isUnauthorized());
  }

  @Test
  void protectedUsersEndpoint_succeedsWithValidJwtAccessToken() throws Exception {
    UUID systemUserUuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(systemUserUuid);
    systemUser.setUsername("superadmin");
    systemUser.setEnabled(true);
    systemUser.setAdmin(true);

    when(systemUserRepository.findByUuid(systemUserUuid)).thenReturn(Optional.of(systemUser));
    when(userService.listUsers(any())).thenReturn(ApiResponse.ok("Users retrieved", List.of()));

    String token = jwtService.generateSystemAccessToken(systemUserUuid);

    mockMvc
        .perform(get("/api/v1/system/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));
  }
}
