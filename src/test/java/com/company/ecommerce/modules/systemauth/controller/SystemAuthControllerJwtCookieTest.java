package com.company.ecommerce.modules.systemauth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.ecommerce.common.exceptions.BusinessException;
import com.company.ecommerce.common.libs.JwtService;
import com.company.ecommerce.common.libs.MessageService;
import com.company.ecommerce.common.responses.ApiErrorResponseWriter;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.configurations.SecurityConfig;
import com.company.ecommerce.modules.systemauth.dto.SystemUserLoginRequestDto;
import com.company.ecommerce.modules.systemauth.dto.SystemUserLoginResponseDto;
import com.company.ecommerce.modules.systemauth.dto.SystemUserProfileResponseDto;
import com.company.ecommerce.modules.systemauth.dto.SystemUserRefreshRequestDto;
import com.company.ecommerce.modules.systemauth.service.SystemAuthService;
import com.company.ecommerce.modules.systemuser.entity.SystemUser;
import com.company.ecommerce.modules.systemuser.repository.SystemUserRepository;
import com.company.ecommerce.modules.user.repository.UserRepository;
import com.company.ecommerce.security.filters.JwtAuthenticationFilter;
import com.company.ecommerce.security.handlers.ApiAccessDeniedHandler;
import com.company.ecommerce.security.handlers.ApiAuthenticationEntryPoint;
import com.company.ecommerce.security.matchers.PublicEndpointRequestMatcher;
import jakarta.servlet.http.Cookie;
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
import org.springframework.test.web.servlet.MvcResult;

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
      "system_user_jwt_from_server=true",
      "jwt.system.access-secret=0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      "jwt.system.access-expiration-ms=60000",
      "jwt.system.refresh-secret=fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210",
      "jwt.system.refresh-expiration-ms=120000",
      "jwt.user.access-secret=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
      "jwt.user.access-expiration-ms=60000",
      "jwt.user.refresh-secret=bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
      "jwt.user.refresh-expiration-ms=120000"
    })
class SystemAuthControllerJwtCookieTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtService jwtService;

  @MockitoBean private SystemAuthService systemAuthService;
  @MockitoBean private SystemUserRepository systemUserRepository;
  @MockitoBean private UserRepository userRepository;
  @MockitoBean private MessageService messageService;

  @Test
  void login_whenJwtFromServerEnabled_setsHttpOnlyCookiesAndReturnsFlag() throws Exception {
    when(systemAuthService.systemAuthLogin(any(SystemUserLoginRequestDto.class)))
        .thenReturn(
            ApiResponse.created(
                "Login Successful",
                new SystemUserLoginResponseDto("sys-access-token", "sys-refresh-token", 120000L)));

    MvcResult result =
        mockMvc
            .perform(
                post("/api/v1/system/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"username\":\"superadmin\",\"password\":\"123456\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.system_user_jwt_from_server").value(true))
            .andExpect(jsonPath("$.data.expiredIn").value(120000L))
            .andExpect(jsonPath("$.data.accessToken").doesNotExist())
            .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
            .andReturn();

    List<String> setCookies = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
    assertThat(setCookies).hasSize(2);

    String accessCookie =
        setCookies.stream()
            .filter(header -> header.startsWith("access_token="))
            .findFirst()
            .orElseThrow();
    assertThat(accessCookie)
        .contains("access_token=sys-access-token")
        .contains("Path=/")
        .contains("Max-Age=60")
        .contains("Secure")
        .contains("HttpOnly")
        .contains("SameSite=Lax");

    String refreshCookie =
        setCookies.stream()
            .filter(header -> header.startsWith("refresh_token="))
            .findFirst()
            .orElseThrow();
    assertThat(refreshCookie)
        .contains("refresh_token=sys-refresh-token")
        .contains("Path=/")
        .contains("Max-Age=120")
        .contains("Secure")
        .contains("HttpOnly")
        .contains("SameSite=Lax");
  }

  @Test
  void me_withAccessTokenCookie_authenticatesSystemUser() throws Exception {
    UUID systemUserUuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(systemUserUuid);
    systemUser.setUsername("superadmin");
    systemUser.setEnabled(true);
    when(systemUserRepository.findByUuid(systemUserUuid)).thenReturn(Optional.of(systemUser));

    SystemUserProfileResponseDto profileDto =
        new SystemUserProfileResponseDto(
            systemUserUuid, "superadmin", true, true, List.of("User:READ"));
    when(systemAuthService.getProfile(eq(systemUserUuid)))
        .thenReturn(ApiResponse.ok("System user profile retrieved successfully", profileDto));

    String token = jwtService.generateSystemAccessToken(systemUserUuid);

    mockMvc
        .perform(get("/api/v1/system/auth/me").cookie(new Cookie("access_token", token)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.uuid").value(systemUserUuid.toString()))
        .andExpect(jsonPath("$.data.username").value("superadmin"));
  }

  @Test
  void refresh_whenJwtFromServerEnabled_readsRefreshCookieAndSetsNewCookies() throws Exception {
    when(systemAuthService.systemAuthRefresh(eq(new SystemUserRefreshRequestDto("old-refresh"))))
        .thenReturn(
            ApiResponse.ok(
                "Token refreshed successfully",
                new SystemUserLoginResponseDto("new-access-token", "new-refresh-token", 120000L)));

    MvcResult result =
        mockMvc
            .perform(
                post("/api/v1/system/auth/refresh")
                    .cookie(new Cookie("refresh_token", "old-refresh")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.system_user_jwt_from_server").value(true))
            .andExpect(jsonPath("$.data.expiredIn").value(120000L))
            .andExpect(jsonPath("$.data.accessToken").doesNotExist())
            .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
            .andReturn();

    List<String> setCookies = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
    assertThat(setCookies).hasSize(2);
    assertThat(setCookies)
        .anySatisfy(
            cookie ->
                assertThat(cookie)
                    .contains("access_token=new-access-token")
                    .contains("HttpOnly")
                    .contains("Secure")
                    .contains("SameSite=Lax")
                    .contains("Path=/"));
    assertThat(setCookies)
        .anySatisfy(
            cookie ->
                assertThat(cookie)
                    .contains("refresh_token=new-refresh-token")
                    .contains("HttpOnly")
                    .contains("Secure")
                    .contains("SameSite=Lax")
                    .contains("Path=/"));
  }

  @Test
  void refresh_whenJwtFromServerEnabledAndCookieMissing_returnsBadRequestAndClearsCookies()
      throws Exception {
    MvcResult result =
        mockMvc
            .perform(post("/api/v1/system/auth/refresh"))
            .andExpect(status().isBadRequest())
            .andReturn();

    assertCookiesCleared(result);
  }

  @Test
  void refresh_whenJwtFromServerEnabledAndTokenInvalid_returnsBadRequestAndClearsCookies()
      throws Exception {
    when(systemAuthService.systemAuthRefresh(eq(new SystemUserRefreshRequestDto("bad-refresh"))))
        .thenThrow(new BusinessException("login.invalidRefreshToken"));

    MvcResult result =
        mockMvc
            .perform(
                post("/api/v1/system/auth/refresh")
                    .cookie(new Cookie("refresh_token", "bad-refresh")))
            .andExpect(status().isBadRequest())
            .andReturn();

    assertCookiesCleared(result);
  }

  private void assertCookiesCleared(MvcResult result) {
    List<String> setCookies = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
    assertThat(setCookies).hasSize(2);
    assertThat(setCookies)
        .anySatisfy(
            cookie ->
                assertThat(cookie)
                    .contains("access_token=;")
                    .contains("Max-Age=0")
                    .contains("HttpOnly")
                    .contains("Secure")
                    .contains("SameSite=Lax")
                    .contains("Path=/"));
    assertThat(setCookies)
        .anySatisfy(
            cookie ->
                assertThat(cookie)
                    .contains("refresh_token=;")
                    .contains("Max-Age=0")
                    .contains("HttpOnly")
                    .contains("Secure")
                    .contains("SameSite=Lax")
                    .contains("Path=/"));
  }
}
