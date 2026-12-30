package com.company.ecommerce.configurations;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuration properties for centralized sensitive data masking in audit and system logs. */
@ConfigurationProperties(prefix = "app.audit.masking")
public record AuditMaskingProperties(String maskValue, List<String> additionalFields) {

  public AuditMaskingProperties {
    if (maskValue == null || maskValue.isBlank()) {
      maskValue = "[REDACTED]";
    }
    if (additionalFields == null) {
      additionalFields = List.of();
    }
  }
}
