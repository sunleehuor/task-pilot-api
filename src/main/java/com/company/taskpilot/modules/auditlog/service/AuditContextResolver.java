package com.company.taskpilot.modules.auditlog.service;

import com.company.taskpilot.common.logging.SensitiveDataMasker;
import com.company.taskpilot.modules.auditlog.enums.ActorType;
import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import com.company.taskpilot.modules.user.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Resolves trusted server-side actor identity and HTTP request metadata for audit events.
 *
 * <p>Never trusts client-supplied user IDs or actor types.
 */
@Component
@RequiredArgsConstructor
public class AuditContextResolver {

  public static final String MDC_REQUEST_ID = "request_id";

  private final SensitiveDataMasker sensitiveDataMasker;

  public ResolvedActor resolveActor() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null || !authentication.isAuthenticated()) {
      return new ResolvedActor(null, ActorType.ANONYMOUS);
    }

    Object principal = authentication.getPrincipal();
    if (principal instanceof SystemUser systemUser) {
      ActorType actorType = systemUser.isAdmin() ? ActorType.ADMIN : ActorType.SYSTEM;
      return new ResolvedActor(systemUser.getUuid(), actorType);
    }

    if (principal instanceof User user) {
      return new ResolvedActor(user.getUuid(), ActorType.USER);
    }

    return new ResolvedActor(null, ActorType.ANONYMOUS);
  }

  public RequestMetadata resolveRequestMetadata() {
    HttpServletRequest request = currentHttpRequest();
    String requestId = resolveRequestId();

    if (request == null) {
      return new RequestMetadata(null, null, requestId);
    }

    String ipAddress = truncate(sanitize(extractClientIp(request)), 64);
    String userAgent = truncate(sanitize(request.getHeader(HttpHeaders.USER_AGENT)), 512);
    return new RequestMetadata(ipAddress, userAgent, requestId);
  }

  private String resolveRequestId() {
    String mdcRequestId = MDC.get(MDC_REQUEST_ID);
    if (mdcRequestId != null && !mdcRequestId.isBlank()) {
      return truncate(sanitize(mdcRequestId), 128);
    }
    return UUID.randomUUID().toString();
  }

  private static HttpServletRequest currentHttpRequest() {
    if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
      return attrs.getRequest();
    }
    return null;
  }

  private static String extractClientIp(HttpServletRequest request) {
    String forwardedFor = request.getHeader("X-Forwarded-For");
    if (forwardedFor != null && !forwardedFor.isBlank()) {
      int commaIdx = forwardedFor.indexOf(',');
      return (commaIdx > 0 ? forwardedFor.substring(0, commaIdx) : forwardedFor).trim();
    }
    return request.getRemoteAddr();
  }

  private String sanitize(String value) {
    return value == null ? null : sensitiveDataMasker.sanitizeForLog(value);
  }

  private static String truncate(String value, int maxLength) {
    if (value == null || value.length() <= maxLength) {
      return value;
    }
    return value.substring(0, maxLength);
  }

  public record ResolvedActor(UUID userId, ActorType actorType) {}

  public record RequestMetadata(String ipAddress, String userAgent, String requestId) {}
}
