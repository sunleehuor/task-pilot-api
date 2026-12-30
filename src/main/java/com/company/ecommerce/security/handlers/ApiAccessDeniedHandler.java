package com.company.ecommerce.security.handlers;

import com.company.ecommerce.common.responses.ApiErrorResponseWriter;
import com.company.ecommerce.modules.auditlog.dto.AuditEvent;
import com.company.ecommerce.modules.auditlog.enums.AuditAction;
import com.company.ecommerce.modules.auditlog.enums.AuditModule;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ApiAccessDeniedHandler implements AccessDeniedHandler {

  private final ApiErrorResponseWriter responseWriter;
  private final ObjectProvider<AuditLogService> auditLogServiceProvider;

  @Override
  public void handle(
      @NonNull HttpServletRequest request,
      @NonNull HttpServletResponse response,
      @NonNull AccessDeniedException accessDeniedException)
      throws IOException {

    AuditLogService auditLogService = auditLogServiceProvider.getIfAvailable();
    if (auditLogService != null) {
      auditLogService.logIndependent(
          AuditEvent.builder()
              .action(AuditAction.ACCESS_DENIED)
              .module(AuditModule.SYSTEM)
              .entityType("ENDPOINT")
              .entityId(request.getRequestURI())
              .description(
                  "Access denied to " + request.getMethod() + " " + request.getRequestURI())
              .critical(false)
              .build());
    }

    responseWriter.write(
        request, response, HttpStatus.FORBIDDEN, "error.youDoNotHavePermissionToAccess");
  }
}
