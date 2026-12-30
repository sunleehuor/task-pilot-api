package com.company.ecommerce.modules.systemuser.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.ecommerce.common.libs.JwtService;
import com.company.ecommerce.common.libs.MessageService;
import com.company.ecommerce.common.responses.ApiErrorResponseWriter;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.configurations.SecurityConfig;
import com.company.ecommerce.modules.role.entity.Permission;
import com.company.ecommerce.modules.role.entity.Role;
import com.company.ecommerce.modules.systemuser.dto.SystemUserResponseDto;
import com.company.ecommerce.modules.systemuser.dto.SystemUserRoleResponseDto;
import com.company.ecommerce.modules.systemuser.entity.SystemUser;
import com.company.ecommerce.modules.systemuser.repository.SystemUserRepository;
import com.company.ecommerce.modules.systemuser.service.SystemUserService;
import com.company.ecommerce.modules.user.repository.UserRepository;
import com.company.ecommerce.security.filters.JwtAuthenticationFilter;
import com.company.ecommerce.security.handlers.ApiAccessDeniedHandler;
import com.company.ecommerce.security.handlers.ApiAuthenticationEntryPoint;
import com.company.ecommerce.security.matchers.PublicEndpointRequestMatcher;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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

@WebMvcTest(controllers = SystemUserController.class)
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
class SystemUserControllerSecurityTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtService jwtService;

  @MockitoBean private SystemUserService systemUserService;
  @MockitoBean private SystemUserRepository systemUserRepository;
  @MockitoBean private UserRepository userRepository;
  @MockitoBean private MessageService messageService;

  @Test
  void list_withoutToken_returnsUnauthorized() throws Exception {
    when(messageService.get("error.authenticationIsRequiredOrTokenInvalid"))
        .thenReturn("Authentication required");

    mockMvc.perform(get("/api/v1/system/system-users")).andExpect(status().isUnauthorized());
  }

  @Test
  void list_withNonAdminWithoutPermission_returnsForbidden() throws Exception {
    when(messageService.get("error.youDoNotHavePermissionToAccess"))
        .thenReturn("You do not have permission to access this resource.");

    String token = mockSystemUserWithPermissions(Set.of());

    mockMvc
        .perform(
            get("/api/v1/system/system-users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isForbidden());
  }

  @Test
  void list_withReadPermission_returnsOk() throws Exception {
    Permission readPerm = new Permission();
    readPerm.setResource("System User");
    readPerm.setAction("READ");
    String token = mockSystemUserWithPermissions(Set.of(readPerm));

    when(systemUserService.listSystemUsers(any()))
        .thenReturn(ApiResponse.ok("System users retrieved successfully", List.of()));

    mockMvc
        .perform(
            get("/api/v1/system/system-users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isOk());
  }

  @Test
  void create_withAdmin_returnsCreated() throws Exception {
    String token = mockAdminSystemUser();
    UUID userUuid = UUID.randomUUID();
    UUID roleUuid = UUID.randomUUID();
    SystemUserResponseDto dto =
        new SystemUserResponseDto(
            userUuid,
            "manager01",
            true,
            false,
            new SystemUserRoleResponseDto(roleUuid, "Catalog Manager"),
            Instant.now(),
            Instant.now());

    when(systemUserService.createSystemUser(any()))
        .thenReturn(ApiResponse.created("System user created successfully", dto));

    mockMvc
        .perform(
            post("/api/v1/system/system-users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"username\":\"manager01\",\"password\":\"secret123\",\"roleUuid\":\""
                        + roleUuid
                        + "\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.uuid").value(userUuid.toString()))
        .andExpect(jsonPath("$.data.role.name").value("Catalog Manager"));
  }

  @Test
  void delete_withOnlyReadPermission_returnsForbidden() throws Exception {
    when(messageService.get("error.youDoNotHavePermissionToAccess"))
        .thenReturn("You do not have permission to access this resource.");

    Permission readPerm = new Permission();
    readPerm.setResource("System User");
    readPerm.setAction("READ");
    String token = mockSystemUserWithPermissions(Set.of(readPerm));

    mockMvc
        .perform(
            delete("/api/v1/system/system-users/" + UUID.randomUUID())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isForbidden());
  }

  private String mockAdminSystemUser() {
    UUID uuid = UUID.randomUUID();
    SystemUser admin = new SystemUser();
    admin.setUuid(uuid);
    admin.setUsername("superadmin");
    admin.setEnabled(true);
    admin.setAdmin(true);
    when(systemUserRepository.findByUuid(uuid)).thenReturn(Optional.of(admin));
    return jwtService.generateSystemAccessToken(uuid);
  }

  private String mockSystemUserWithPermissions(Set<Permission> permissions) {
    UUID uuid = UUID.randomUUID();
    Role role = new Role();
    role.setUuid(UUID.randomUUID());
    role.setName("Custom");
    role.setPermissions(permissions);

    SystemUser user = new SystemUser();
    user.setUuid(uuid);
    user.setUsername("staff01");
    user.setEnabled(true);
    user.setAdmin(false);
    user.setRole(role);
    when(systemUserRepository.findByUuid(uuid)).thenReturn(Optional.of(user));
    return jwtService.generateSystemAccessToken(uuid);
  }
}
