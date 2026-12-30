package com.company.taskpilot.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;

class RequestCorrelationFilterTest {

  private final SensitiveDataMasker masker = new SensitiveDataMasker(new ObjectMapper());
  private final RequestCorrelationFilter filter = new RequestCorrelationFilter(masker);

  @AfterEach
  void tearDown() {
    MDC.clear();
  }

  @Test
  void doFilter_setsAndClearsCorrelationIdsAndRejectsMaliciousHeaders() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("X-Request-Id", "bad\r\nheader");
    MockHttpServletResponse response = new MockHttpServletResponse();

    FilterChain chain =
        (req, res) -> {
          assertThat(MDC.get("request_id")).isNotBlank().doesNotContain("\r", "\n", "bad");
          assertThat(MDC.get("trace_id")).isNotBlank();
        };

    filter.doFilter(request, response, chain);

    assertThat(response.getHeader("X-Request-Id")).isNotBlank();
    assertThat(MDC.get("request_id")).isNull();
    assertThat(MDC.get("trace_id")).isNull();
  }
}
