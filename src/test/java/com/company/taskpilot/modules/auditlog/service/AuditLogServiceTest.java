package com.company.taskpilot.modules.auditlog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.taskpilot.common.exceptions.BusinessException;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.logging.SensitiveDataMasker;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auditlog.dto.AuditEvent;
import com.company.taskpilot.modules.auditlog.dto.AuditLogFilterRequest;
import com.company.taskpilot.modules.auditlog.dto.AuditLogResponseDto;
import com.company.taskpilot.modules.auditlog.entity.AuditLog;
import com.company.taskpilot.modules.auditlog.enums.ActorType;
import com.company.taskpilot.modules.auditlog.enums.AuditAction;
import com.company.taskpilot.modules.auditlog.enums.AuditModule;
import com.company.taskpilot.modules.auditlog.mapper.AuditLogMapper;
import com.company.taskpilot.modules.auditlog.repository.AuditLogRepository;
import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import com.company.taskpilot.modules.user.entity.User;
import jakarta.persistence.Entity;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

  @Mock private AuditLogRepository auditLogRepository;
  @Mock private MessageService messageService;

  private SensitiveDataMasker sensitiveDataMasker;
  private AuditLogService auditLogService;

  @BeforeEach
  void setUp() {
    sensitiveDataMasker = new SensitiveDataMasker(new ObjectMapper());
    AuditContextResolver contextResolver = new AuditContextResolver(sensitiveDataMasker);
    auditLogService =
        new AuditLogService(
            auditLogRepository,
            new AuditLogMapper(),
            contextResolver,
            sensitiveDataMasker,
            messageService);
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
    RequestContextHolder.resetRequestAttributes();
    MDC.clear();
  }

  @Test
  void log_withAuthenticatedAdminAndHttpContext_capturesContextAndSanitizesPayloads() {
    UUID adminUuid = UUID.randomUUID();
    SystemUser admin = new SystemUser();
    admin.setUuid(adminUuid);
    admin.setAdmin(true);
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(admin, null, List.of()));

    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("X-Forwarded-For", "203.0.113.10, 10.0.0.1");
    request.addHeader("User-Agent", "Mozilla/5.0");
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    MDC.put("request_id", "req-12345");

    when(auditLogRepository.save(any(AuditLog.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    auditLogService.log(
        AuditEvent.builder()
            .userId(UUID.randomUUID()) // must be ignored when authenticated
            .action(AuditAction.UPDATE)
            .module(AuditModule.USER)
            .entityType("USER")
            .entityId("user-42")
            .oldValue(Map.of("phoneNumber", "012345678", "password", "oldSecret", "enabled", true))
            .newValue(Map.of("phoneNumber", "098765432", "password", "newSecret", "enabled", false))
            .description("User updated")
            .build());

    ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
    verify(auditLogRepository).save(captor.capture());

    AuditLog saved = captor.getValue();
    assertThat(saved.getUserId()).isEqualTo(adminUuid);
    assertThat(saved.getActorType()).isEqualTo(ActorType.ADMIN);
    assertThat(saved.getIpAddress()).isEqualTo("203.0.113.10");
    assertThat(saved.getUserAgent()).isEqualTo("Mozilla/5.0");
    assertThat(saved.getRequestId()).isEqualTo("req-12345");
    assertThat(saved.getCreatedAt()).isNotNull();
    assertThat(saved.getOldValue())
        .containsEntry("phoneNumber", "[REDACTED]")
        .containsEntry("password", "[REDACTED]")
        .containsEntry("enabled", true);
    assertThat(saved.getNewValue())
        .containsEntry("phoneNumber", "[REDACTED]")
        .containsEntry("password", "[REDACTED]")
        .containsEntry("enabled", false);
  }

  @Test
  void log_withAuthenticatedEndUser_setsActorTypeUser() {
    UUID userUuid = UUID.randomUUID();
    User user = new User();
    user.setUuid(userUuid);
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(user, null, List.of()));

    when(auditLogRepository.save(any(AuditLog.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.PASSWORD_CHANGE)
            .module(AuditModule.END_USER)
            .entityType("USER")
            .entityId(userUuid.toString())
            .build());

    ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
    verify(auditLogRepository).save(captor.capture());
    assertThat(captor.getValue().getUserId()).isEqualTo(userUuid);
    assertThat(captor.getValue().getActorType()).isEqualTo(ActorType.USER);
  }

  @Test
  void log_withoutAuthentication_defaultsToAnonymous() {
    when(auditLogRepository.save(any(AuditLog.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.ACCESS_DENIED)
            .module(AuditModule.SYSTEM)
            .entityType("ENDPOINT")
            .entityId("/api/v1/audit-logs")
            .build());

    ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
    verify(auditLogRepository).save(captor.capture());
    assertThat(captor.getValue().getUserId()).isNull();
    assertThat(captor.getValue().getActorType()).isEqualTo(ActorType.ANONYMOUS);
  }

  @Test
  void log_preventsRecursiveAuditLogging() {
    doAnswer(
            invocation -> {
              // Simulate a recursive call triggered during persistence
              auditLogService.log(
                  AuditEvent.builder()
                      .action(AuditAction.CREATE)
                      .module(AuditModule.SYSTEM)
                      .build());
              return invocation.getArgument(0);
            })
        .when(auditLogRepository)
        .save(any(AuditLog.class));

    auditLogService.log(
        AuditEvent.builder().action(AuditAction.CREATE).module(AuditModule.ROLE).build());

    verify(auditLogRepository).save(any(AuditLog.class));
  }

  @Test
  void log_whenCriticalTrue_propagatesPersistenceFailureForTransactionRollback() {
    when(auditLogRepository.save(any(AuditLog.class)))
        .thenThrow(new IllegalStateException("DB error"));

    assertThatThrownBy(
            () ->
                auditLogService.log(
                    AuditEvent.builder()
                        .action(AuditAction.CREATE)
                        .module(AuditModule.ROLE)
                        .critical(true)
                        .build()))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void log_whenCriticalFalse_swallowsPersistenceFailure() {
    when(auditLogRepository.save(any(AuditLog.class)))
        .thenThrow(new IllegalStateException("DB error"));

    auditLogService.log(
        AuditEvent.builder()
            .action(AuditAction.LOGIN_FAILED)
            .module(AuditModule.AUTH)
            .critical(false)
            .build());

    verify(auditLogRepository).save(any(AuditLog.class));
  }

  @Test
  @SuppressWarnings("unchecked")
  void listAuditLogs_withInvalidDateRange_throwsBusinessException() {
    AuditLogFilterRequest filter =
        new AuditLogFilterRequest(
            null,
            null,
            null,
            null,
            null,
            null,
            Instant.parse("2026-12-02T00:00:00Z"),
            Instant.parse("2026-12-01T00:00:00Z"));

    assertThatThrownBy(() -> auditLogService.listAuditLogs(filter, PageRequest.of(0, 20)))
        .isInstanceOf(BusinessException.class)
        .hasMessage("auditLog.invalidDateRange");

    verify(auditLogRepository, never()).findAll(any(Specification.class), any(PageRequest.class));
  }

  @Test
  void getAuditLogsByEntity_withTenantId_usesTenantScopedQuery() {
    UUID tenantId = UUID.randomUUID();
    AuditLog entity = new AuditLog();
    entity.setId(UUID.randomUUID());
    entity.setTenantId(tenantId);
    entity.setAction(AuditAction.UPDATE);
    entity.setModule(AuditModule.PRODUCT);
    entity.setActorType(ActorType.ADMIN);
    entity.setCreatedAt(Instant.now());

    when(auditLogRepository.findByTenantIdAndEntityTypeAndEntityId(
            tenantId, "PRODUCT", "prod-1", PageRequest.of(0, 20)))
        .thenReturn(new PageImpl<>(List.of(entity)));
    when(messageService.get("auditLog.listed")).thenReturn("Audit logs retrieved successfully");

    ApiResponse<List<AuditLogResponseDto>> response =
        auditLogService.getAuditLogsByEntity("PRODUCT", "prod-1", tenantId, PageRequest.of(0, 20));

    assertThat(response.data()).hasSize(1);
    assertThat(response.data().getFirst().tenantId()).isEqualTo(tenantId);
  }

  @Test
  void auditLogEntity_isMarkedImmutable() {
    assertThat(AuditLog.class.isAnnotationPresent(Entity.class)).isTrue();
    assertThat(AuditLog.class.isAnnotationPresent(Immutable.class)).isTrue();
  }
}
