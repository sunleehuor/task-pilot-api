package com.company.ecommerce.common.exceptions;

import com.company.ecommerce.common.libs.MessageService;
import com.company.ecommerce.common.logging.SensitiveDataMasker;
import com.company.ecommerce.common.responses.ApiErrorResponse;
import com.company.ecommerce.modules.auditlog.dto.AuditEvent;
import com.company.ecommerce.modules.auditlog.enums.AuditAction;
import com.company.ecommerce.modules.auditlog.enums.AuditModule;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

  private final MessageService messageService;
  private final ObjectProvider<SensitiveDataMasker> sensitiveDataMaskerProvider;
  private final ObjectProvider<AuditLogService> auditLogServiceProvider;

  // 404 - Resource not found
  @ExceptionHandler(ResourceNotFoundException.class)
  public ResponseEntity<ApiErrorResponse> handleResourceNotFound(
      ResourceNotFoundException exception, HttpServletRequest request) {
    return buildResponse(HttpStatus.NOT_FOUND, messageService.get(exception.getMessage()), request);
  }

  // 400 - Business rule violation
  @ExceptionHandler(BusinessException.class)
  public ResponseEntity<ApiErrorResponse> handleBusinessException(
      BusinessException exception, HttpServletRequest request) {
    return buildResponse(
        HttpStatus.BAD_REQUEST, messageService.get(exception.getMessage()), request);
  }

  // 400 - Validation errors
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiErrorResponse> handleValidationException(
      MethodArgumentNotValidException exception, HttpServletRequest request) {
    String message =
        exception.getBindingResult().getFieldErrors().stream()
            .map(DefaultMessageSourceResolvable::getDefaultMessage)
            .collect(Collectors.joining(", "));

    return buildResponse(HttpStatus.BAD_REQUEST, message, request);
  }

  // 403 - Access denied (method-level @PreAuthorize)
  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ApiErrorResponse> handleAccessDeniedException(
      AccessDeniedException exception, HttpServletRequest request) {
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
    return buildResponse(
        HttpStatus.FORBIDDEN, messageService.get("error.youDoNotHavePermissionToAccess"), request);
  }

  // 500 - Unexpected errors
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiErrorResponse> handleGlobalException(
      Exception exception, HttpServletRequest request) {
    SensitiveDataMasker masker = sensitiveDataMaskerProvider.getIfAvailable();
    String safeUri =
        masker != null ? masker.sanitizeForLog(request.getRequestURI()) : request.getRequestURI();
    String safeMsg =
        masker != null ? masker.sanitizeForLog(exception.getMessage()) : exception.getMessage();
    log.error(
        "Unhandled exception for request {} ({}: {})",
        safeUri,
        exception.getClass().getSimpleName(),
        safeMsg);
    return buildResponse(
        HttpStatus.INTERNAL_SERVER_ERROR, messageService.get("error.unexpected"), request);
  }

  // Reusable response builder
  private ResponseEntity<ApiErrorResponse> buildResponse(
      HttpStatus status, String message, HttpServletRequest request) {
    ApiErrorResponse response = ApiErrorResponse.of(status, message, request.getRequestURI());

    return ResponseEntity.status(status).body(response);
  }
}
