package com.company.ecommerce.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import com.company.ecommerce.configurations.AuditMaskingProperties;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class SensitiveDataMaskerTest {

  private final ObjectMapper objectMapper = new ObjectMapper();
  private final SensitiveDataMasker masker = new SensitiveDataMasker(objectMapper);

  @Test
  void sanitizeToMap_masksPersonalAuthAndFinancialFieldsCaseInsensitively() {
    Map<String, Object> input =
        Map.ofEntries(
            Map.entry("username", "john123"),
            Map.entry("PASSWORD", "mypassword"),
            Map.entry("phone_number", "0123456789"),
            Map.entry("Email", "john@example.com"),
            Map.entry("accessToken", "eyJhbGciOiJIUzI1NiJ9.payload.sig"),
            Map.entry("refresh_token", "refresh-secret"),
            Map.entry("cvv", "999"),
            Map.entry("CreditCardNumber", "4111111111111111"),
            Map.entry("role", "ADMIN"),
            Map.entry("price", 100));

    Map<String, Object> result = masker.sanitizeToMap(input);

    assertThat(result)
        .containsEntry("username", "[REDACTED]")
        .containsEntry("PASSWORD", "[REDACTED]")
        .containsEntry("phone_number", "[REDACTED]")
        .containsEntry("Email", "[REDACTED]")
        .containsEntry("accessToken", "[REDACTED]")
        .containsEntry("refresh_token", "[REDACTED]")
        .containsEntry("cvv", "[REDACTED]")
        .containsEntry("CreditCardNumber", "[REDACTED]")
        .containsEntry("role", "ADMIN")
        .containsEntry("price", 100);
  }

  @Test
  void sanitizeToMap_masksNestedObjectsCollectionsAndArrays() {
    Map<String, Object> nested =
        Map.of(
            "customer",
            Map.of(
                "fullName", "Jane Doe",
                "phoneNumber", "099888777",
                "tier", "GOLD"),
            "payments",
            List.of(
                Map.of("cardNumber", "4242424242424242", "amount", 50),
                Map.of("bankAccountNumber", "1234567890", "currency", "USD")),
            "integrations",
            new Object[] {Map.of("apiKey", "sk_live_123", "label", "primary")});

    Map<String, Object> result = masker.sanitizeToMap(nested);

    @SuppressWarnings("unchecked")
    Map<String, Object> customer = (Map<String, Object>) result.get("customer");
    assertThat(customer)
        .containsEntry("fullName", "[REDACTED]")
        .containsEntry("phoneNumber", "[REDACTED]")
        .containsEntry("tier", "GOLD");

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> payments = (List<Map<String, Object>>) result.get("payments");
    assertThat(payments.get(0))
        .containsEntry("cardNumber", "[REDACTED]")
        .containsEntry("amount", 50);
    assertThat(payments.get(1))
        .containsEntry("bankAccountNumber", "[REDACTED]")
        .containsEntry("currency", "USD");

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> integrations = (List<Map<String, Object>>) result.get("integrations");
    assertThat(integrations.get(0))
        .containsEntry("apiKey", "[REDACTED]")
        .containsEntry("label", "primary");
  }

  @Test
  void sanitizeToMap_supportsConfigurableAdditionalFields() {
    SensitiveDataMasker customMasker =
        new SensitiveDataMasker(
            objectMapper, new AuditMaskingProperties("***", List.of("internal_tax_id")));

    Map<String, Object> result =
        customMasker.sanitizeToMap(Map.of("internalTaxId", "TAX-999", "status", "ACTIVE"));

    assertThat(result).containsEntry("internalTaxId", "***").containsEntry("status", "ACTIVE");
  }

  @Test
  void sanitizeForLog_preventsLogInjectionAndMasksTokensAndKeyValues() {
    String raw =
        "Auth failed\r\nFakeLogEntry Authorization: Bearer abc.def.ghi password=supersecret";

    String sanitized = masker.sanitizeForLog(raw);

    assertThat(sanitized).doesNotContain("\r", "\n", "abc.def.ghi", "supersecret");
    assertThat(sanitized).contains("Bearer [REDACTED]").contains("password=[REDACTED]");
  }
}
