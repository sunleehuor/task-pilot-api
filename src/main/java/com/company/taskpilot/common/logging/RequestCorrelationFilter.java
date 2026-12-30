package com.company.taskpilot.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.jspecify.annotations.NonNull;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Populates sanitized {@code request_id} and {@code trace_id} in SLF4J {@link MDC} for every HTTP
 * request and echoes {@code X-Request-Id} in the response headers.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestCorrelationFilter extends OncePerRequestFilter {

  public static final String HEADER_REQUEST_ID = "X-Request-Id";
  public static final String HEADER_TRACE_ID = "X-Trace-Id";
  public static final String MDC_REQUEST_ID = "request_id";
  public static final String MDC_TRACE_ID = "trace_id";

  private static final Pattern SAFE_ID_PATTERN = Pattern.compile("^[A-Za-z0-9\\-_.]{1,128}$");

  private final SensitiveDataMasker sensitiveDataMasker;

  @Autowired
  public RequestCorrelationFilter(ObjectProvider<SensitiveDataMasker> sensitiveDataMaskerProvider) {
    this.sensitiveDataMasker = sensitiveDataMaskerProvider.getIfAvailable();
  }

  RequestCorrelationFilter(SensitiveDataMasker sensitiveDataMasker) {
    this.sensitiveDataMasker = sensitiveDataMasker;
  }

  @Override
  protected void doFilterInternal(
      @NonNull HttpServletRequest request,
      @NonNull HttpServletResponse response,
      @NonNull FilterChain filterChain)
      throws ServletException, IOException {

    String requestId = resolveOrGenerateId(request.getHeader(HEADER_REQUEST_ID));
    String traceId = resolveOrGenerateId(request.getHeader(HEADER_TRACE_ID));

    MDC.put(MDC_REQUEST_ID, requestId);
    MDC.put(MDC_TRACE_ID, traceId);
    response.setHeader(HEADER_REQUEST_ID, requestId);

    try {
      filterChain.doFilter(request, response);
    } finally {
      MDC.remove(MDC_REQUEST_ID);
      MDC.remove(MDC_TRACE_ID);
    }
  }

  private String resolveOrGenerateId(String candidate) {
    if (candidate != null) {
      String sanitized =
          (sensitiveDataMasker != null
                  ? sensitiveDataMasker.sanitizeForLog(candidate)
                  : candidate.replace('\r', ' ').replace('\n', ' ').replace('\t', ' '))
              .trim();
      if (SAFE_ID_PATTERN.matcher(sanitized).matches()) {
        return sanitized;
      }
    }
    return UUID.randomUUID().toString();
  }
}
