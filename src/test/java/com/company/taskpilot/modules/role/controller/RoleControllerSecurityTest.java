package com.company.taskpilot.modules.role.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import com.company.taskpilot.modules.role.dto.PermissionResponseDto;
import com.company.taskpilot.modules.role.dto.RoleResponseDto;
import com.company.taskpilot.modules.role.service.RoleService;
import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import com.company.taskpilot.modules.systemuser.repository.SystemUserRepository;
import com.company.taskpilot.modules.user.repository.UserRepository;
import com.company.taskpilot.security.filters.JwtAuthenticationFilter;
import com.company.taskpilot.security.handlers.ApiAccessDeniedHandler;
import com.company.taskpilot.security.handlers.ApiAuthenticationEntryPoint;
import com.company.taskpilot.security.matchers.PublicEndpointRequestMatcher;
import java.time.Instant;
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

@WebMvcTest(controllers = RoleController.class)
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
class RoleControllerSecurityTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtService jwtService;

  @MockitoBean private RoleService roleService;
  @MockitoBean private SystemUserRepository systemUserRepository;
  @MockitoBean private UserRepository userRepository;
  @MockitoBean private MessageService messageService;

  @Test
  void rolesEndpoint_withoutToken_returnsUnauthorized() throws Exception {
    when(messageService.get("error.authenticationIsRequiredOrTokenInvalid"))
        .thenReturn("Authentication required");

    mockMvc.perform(get("/api/v1/system/roles")).andExpect(status().isUnauthorized());
  }

  @Test
  void rolesEndpoint_withUserAccessToken_returnsUnauthorized() throws Exception {
    when(messageService.get("error.authenticationIsRequiredOrTokenInvalid"))
        .thenReturn("Authentication required");

    String userToken = jwtService.generateUserAccessToken(UUID.randomUUID());

    mockMvc
        .perform(
            get("/api/v1/system/roles").header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void createRole_withSystemToken_returnsCreated() throws Exception {
    String token = mockAuthenticatedSystemUser();
    UUID roleUuid = UUID.randomUUID();
    RoleResponseDto dto =
        new RoleResponseDto(
            roleUuid,
            "Catalog Manager",
            "Manages catalog",
            List.of(),
            Instant.now(),
            Instant.now());

    when(roleService.createRole(any()))
        .thenReturn(ApiResponse.created("Role created successfully", dto));

    mockMvc
        .perform(
            post("/api/v1/system/roles")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Catalog Manager\",\"description\":\"Manages catalog\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.uuid").value(roleUuid.toString()))
        .andExpect(jsonPath("$.data.name").value("Catalog Manager"));
  }

  @Test
  void listPermissions_withSystemToken_returnsOk() throws Exception {
    String token = mockAuthenticatedSystemUser();
    UUID permUuid = UUID.randomUUID();
    PermissionResponseDto dto =
        new PermissionResponseDto(permUuid, "User", "READ", Instant.now(), Instant.now());

    when(roleService.listPermissions(any()))
        .thenReturn(ApiResponse.ok("Permissions retrieved successfully", List.of(dto)));

    mockMvc
        .perform(
            get("/api/v1/system/roles/permissions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].uuid").value(permUuid.toString()))
        .andExpect(jsonPath("$.data[0].resource").value("User"))
        .andExpect(jsonPath("$.data[0].action").value("READ"));
  }

  @Test
  void assignPermissions_withSystemToken_returnsOk() throws Exception {
    String token = mockAuthenticatedSystemUser();
    UUID roleUuid = UUID.randomUUID();
    UUID permUuid = UUID.randomUUID();
    PermissionResponseDto permDto =
        new PermissionResponseDto(permUuid, "User", "READ", Instant.now(), Instant.now());
    RoleResponseDto dto =
        new RoleResponseDto(
            roleUuid, "Viewer", null, List.of(permDto), Instant.now(), Instant.now());

    when(roleService.assignPermissions(eq(roleUuid), any()))
        .thenReturn(ApiResponse.ok("Role permissions updated successfully", dto));

    mockMvc
        .perform(
            put("/api/v1/system/roles/" + roleUuid + "/permissions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"permissionUuids\":[\"" + permUuid + "\"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.permissions[0].uuid").value(permUuid.toString()));
  }

  @Test
  void deleteRole_withSystemToken_returnsOk() throws Exception {
    String token = mockAuthenticatedSystemUser();
    UUID roleUuid = UUID.randomUUID();

    when(roleService.deleteRole(roleUuid))
        .thenReturn(ApiResponse.ok("Role deleted successfully", null));

    mockMvc
        .perform(
            delete("/api/v1/system/roles/" + roleUuid)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isOk());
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
