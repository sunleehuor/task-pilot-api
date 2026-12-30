package com.company.ecommerce.modules.auditlog.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.ecommerce.common.exceptions.ResourceNotFoundException;
import com.company.ecommerce.common.libs.JwtService;
import com.company.ecommerce.common.libs.MessageService;
import com.company.ecommerce.common.responses.ApiErrorResponseWriter;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.configurations.SecurityConfig;
import com.company.ecommerce.modules.auditlog.dto.AuditLogResponseDto;
import com.company.ecommerce.modules.auditlog.enums.ActorType;
import com.company.ecommerce.modules.auditlog.enums.AuditAction;
import com.company.ecommerce.modules.auditlog.enums.AuditModule;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import com.company.ecommerce.modules.role.entity.Permission;
import com.company.ecommerce.modules.role.entity.Role;
import com.company.ecommerce.modules.systemuser.entity.SystemUser;
import com.company.ecommerce.modules.systemuser.repository.SystemUserRepository;
import com.company.ecommerce.modules.user.repository.UserRepository;
import com.company.ecommerce.security.filters.JwtAuthenticationFilter;
import com.company.ecommerce.security.handlers.ApiAccessDeniedHandler;
import com.company.ecommerce.security.handlers.ApiAuthenticationEntryPoint;
import com.company.ecommerce.security.matchers.PublicEndpointRequestMatcher;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AuditLogController.class)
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
class AuditLogControllerSecurityTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtService jwtService;

  @MockitoBean private AuditLogService auditLogService;
  @MockitoBean private SystemUserRepository systemUserRepository;
  @MockitoBean private UserRepository userRepository;
  @MockitoBean private MessageService messageService;

  @Test
  void listAuditLogs_withoutToken_returnsUnauthorized() throws Exception {
    when(messageService.get("error.authenticationIsRequiredOrTokenInvalid"))
        .thenReturn("Authentication required");

    mockMvc.perform(get("/api/v1/audit-logs")).andExpect(status().isUnauthorized());
  }

  @Test
  void listAuditLogs_withoutAuditPermission_returnsForbidden() throws Exception {
    UUID userUuid = UUID.randomUUID();
    SystemUser regularSystemUser = buildSystemUser(userUuid, false, Set.of());
    String token = jwtService.generateSystemAccessToken(userUuid);

    when(systemUserRepository.findByUuid(userUuid)).thenReturn(Optional.of(regularSystemUser));
    when(messageService.get("error.youDoNotHavePermissionToAccess"))
        .thenReturn("You do not have permission");

    mockMvc
        .perform(get("/api/v1/audit-logs").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isForbidden());
  }

  @Test
  void listAuditLogs_withAuditLogReadPermission_returnsOk() throws Exception {
    UUID userUuid = UUID.randomUUID();
    Permission permission = new Permission();
    permission.setResource("Audit Log");
    permission.setAction("READ");
    SystemUser auditor = buildSystemUser(userUuid, false, Set.of(permission));
    String token = jwtService.generateSystemAccessToken(userUuid);

    AuditLogResponseDto dto =
        new AuditLogResponseDto(
            UUID.randomUUID(),
            null,
            userUuid,
            ActorType.SYSTEM,
            AuditAction.UPDATE,
            AuditModule.ROLE,
            "ROLE",
            "role-1",
            "Role updated",
            Map.of("name", "Old"),
            Map.of("name", "New"),
            "127.0.0.1",
            "JUnit",
            "req-1",
            Instant.now());

    when(systemUserRepository.findByUuid(userUuid)).thenReturn(Optional.of(auditor));
    when(auditLogService.listAuditLogs(any(), any()))
        .thenReturn(
            ApiResponse.ok(
                "Audit logs retrieved successfully",
                List.of(dto),
                ApiResponse.PaginationMeta.of(0, 20, 1, 1)));

    mockMvc
        .perform(get("/api/v1/audit-logs").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data[0].module").value("ROLE"));
  }

  @Test
  void getAuditLogById_withAdmin_returnsOkOrNotFound() throws Exception {
    UUID adminUuid = UUID.randomUUID();
    UUID logId = UUID.randomUUID();
    SystemUser admin = buildSystemUser(adminUuid, true, Set.of());
    String token = jwtService.generateSystemAccessToken(adminUuid);

    when(systemUserRepository.findByUuid(adminUuid)).thenReturn(Optional.of(admin));
    when(auditLogService.getAuditLogById(eq(logId)))
        .thenThrow(new ResourceNotFoundException("auditLog.notFound"));
    when(messageService.get("auditLog.notFound")).thenReturn("Audit log not found");

    mockMvc
        .perform(
            get("/api/v1/audit-logs/{id}", logId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isNotFound());
  }

  @Test
  void updateAndDeleteAuditLogEndpoints_doNotExist() throws Exception {
    UUID adminUuid = UUID.randomUUID();
    UUID logId = UUID.randomUUID();
    SystemUser admin = buildSystemUser(adminUuid, true, Set.of());
    String token = jwtService.generateSystemAccessToken(adminUuid);

    when(systemUserRepository.findByUuid(adminUuid)).thenReturn(Optional.of(admin));

    int putStatus =
        mockMvc
            .perform(
                put("/api/v1/audit-logs/{id}", logId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andReturn()
            .getResponse()
            .getStatus();
    assertThat(putStatus).isNotIn(200, 201, 204);

    int deleteStatus =
        mockMvc
            .perform(
                delete("/api/v1/audit-logs/{id}", logId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andReturn()
            .getResponse()
            .getStatus();
    assertThat(deleteStatus).isNotIn(200, 201, 204);

    verifyNoInteractions(auditLogService);
  }

  private static SystemUser buildSystemUser(
      UUID uuid, boolean isAdmin, Set<Permission> permissions) {
    Role role = new Role();
    role.setName("Test Role");
    role.setPermissions(permissions);

    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(uuid);
    systemUser.setUsername("auditor");
    systemUser.setEnabled(true);
    systemUser.setAdmin(isAdmin);
    systemUser.setRole(role);
    return systemUser;
  }
}
