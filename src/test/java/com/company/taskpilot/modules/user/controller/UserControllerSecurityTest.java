package com.company.taskpilot.modules.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.taskpilot.common.libs.JwtService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiErrorResponseWriter;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.configurations.SecurityConfig;
import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import com.company.taskpilot.modules.systemuser.repository.SystemUserRepository;
import com.company.taskpilot.modules.user.dto.UserResponseDto;
import com.company.taskpilot.modules.user.entity.User;
import com.company.taskpilot.modules.user.repository.UserRepository;
import com.company.taskpilot.modules.user.service.UserService;
import com.company.taskpilot.security.filters.JwtAuthenticationFilter;
import com.company.taskpilot.security.handlers.ApiAccessDeniedHandler;
import com.company.taskpilot.security.handlers.ApiAuthenticationEntryPoint;
import com.company.taskpilot.security.matchers.PublicEndpointRequestMatcher;
import java.time.Instant;
import java.time.LocalDate;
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

@WebMvcTest(controllers = UserController.class)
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
class UserControllerSecurityTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtService jwtService;

  @MockitoBean private UserService userService;
  @MockitoBean private SystemUserRepository systemUserRepository;
  @MockitoBean private UserRepository userRepository;
  @MockitoBean private MessageService messageService;

  @Test
  void responseDto_doesNotLeakPasswordOrInternalId() throws Exception {
    String token = mockAuthenticatedSystemUser();
    UUID userUuid = UUID.randomUUID();
    UserResponseDto dto =
        new UserResponseDto(
            userUuid,
            "855",
            "12345678",
            "John Doe",
            LocalDate.of(1998, 5, 15),
            true,
            Instant.now(),
            Instant.now());
    when(userService.getUserByUuid(userUuid)).thenReturn(ApiResponse.ok("User fetched", dto));

    mockMvc
        .perform(
            get("/api/v1/system/users/{uuid}", userUuid)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.uuid").value(userUuid.toString()))
        .andExpect(jsonPath("$.data.password").doesNotExist())
        .andExpect(jsonPath("$.data.id").doesNotExist());
  }

  @Test
  void refreshToken_cannotBeUsedAsAccessToken() throws Exception {
    UUID systemUserUuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(systemUserUuid);
    systemUser.setUsername("superadmin");
    systemUser.setEnabled(true);
    systemUser.setAdmin(true);
    when(systemUserRepository.findByUuid(systemUserUuid)).thenReturn(Optional.of(systemUser));

    String refreshToken = jwtService.generateSystemRefreshToken(systemUserUuid);

    mockMvc
        .perform(
            get("/api/v1/system/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + refreshToken))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void userAccessToken_cannotBeUsedOnSystemRoutes() throws Exception {
    UUID userUuid = UUID.randomUUID();
    User user = new User();
    user.setUuid(userUuid);
    user.setEnabled(true);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));

    String userAccessToken = jwtService.generateUserAccessToken(userUuid);

    mockMvc
        .perform(
            get("/api/v1/system/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + userAccessToken))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void createUser_rejectsSqlInjectionInPhoneFields() throws Exception {
    String token = mockAuthenticatedSystemUser();

    mockMvc
        .perform(
            post("/api/v1/system/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"phoneCode\":\"855\",\"phoneNumber\":\"123' OR 1=1\",\"password\":\"secret123\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void createUser_withShortOrTooLongName_returnsBadRequest() throws Exception {
    String token = mockAuthenticatedSystemUser();

    mockMvc
        .perform(
            post("/api/v1/system/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "phoneCode": "855",
                      "phoneNumber": "12345678",
                      "password": "secret123",
                      "name": "ab"
                    }
                    """))
        .andExpect(status().isBadRequest());

    mockMvc
        .perform(
            post("/api/v1/system/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "phoneCode": "855",
                      "phoneNumber": "12345678",
                      "password": "secret123",
                      "name": "%s"
                    }
                    """
                        .formatted("a".repeat(51))))
        .andExpect(status().isBadRequest());
  }

  @Test
  void updateUser_withShortOrTooLongName_returnsBadRequest() throws Exception {
    String token = mockAuthenticatedSystemUser();
    UUID userUuid = UUID.randomUUID();

    mockMvc
        .perform(
            put("/api/v1/system/users/{uuid}", userUuid)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "phoneCode": "855",
                      "phoneNumber": "12345678",
                      "name": "ab"
                    }
                    """))
        .andExpect(status().isBadRequest());

    mockMvc
        .perform(
            put("/api/v1/system/users/{uuid}", userUuid)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "phoneCode": "855",
                      "phoneNumber": "12345678",
                      "name": "%s"
                    }
                    """
                        .formatted("a".repeat(51))))
        .andExpect(status().isBadRequest());
  }

  @Test
  void listUsers_handlesQueryParamsSafely() throws Exception {
    String token = mockAuthenticatedSystemUser();
    when(userService.listUsers(any())).thenReturn(ApiResponse.ok("Listed", List.of()));

    mockMvc
        .perform(
            get("/api/v1/system/users")
                .param("pageIndex", "2")
                .param("size", "10")
                .param("sort", "createdAt,desc")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));

    verify(userService)
        .listUsers(
            argThat(pageable -> pageable.getPageNumber() == 2 && pageable.getPageSize() == 10));
  }

  private String mockAuthenticatedSystemUser() {
    UUID systemUserUuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(systemUserUuid);
    systemUser.setUsername("superadmin");
    systemUser.setEnabled(true);
    systemUser.setAdmin(true);
    when(systemUserRepository.findByUuid(systemUserUuid)).thenReturn(Optional.of(systemUser));
    return jwtService.generateSystemAccessToken(systemUserUuid);
  }
}
