package com.company.taskpilot.common.logging;

import com.company.taskpilot.configurations.AuditMaskingProperties;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Centralized sensitive data masking and sanitization utility for audit logs and system logs.
 *
 * <p>Recursively masks sensitive fields in nested objects, maps, collections, arrays, and JSON
 * payloads using case-insensitive normalized field matching, and sanitizes log strings against log
 * injection and credential leakage.
 */
@Component
public class SensitiveDataMasker {

  public static final String DEFAULT_MASK = "[REDACTED]";

  private static final Set<String> DEFAULT_SENSITIVE_FIELDS =
      Set.of(
          // Personal Information
          "password",
          "confirmpassword",
          "oldpassword",
          "newpassword",
          "currentpassword",
          "phonenumber",
          "mobilenumber",
          "phone",
          "mobile",
          "email",
          "emailaddress",
          "username",
          "fullname",
          "firstname",
          "lastname",
          "dob",
          "dateofbirth",
          "nationalid",
          "passportnumber",
          "homeaddress",
          "address",
          // Authentication & Security Information
          "accesstoken",
          "refreshtoken",
          "jwt",
          "token",
          "idtoken",
          "authorization",
          "authheader",
          "apikey",
          "secretkey",
          "secret",
          "clientsecret",
          "sessionid",
          "cookie",
          "cookies",
          "setcookie",
          "otp",
          "pin",
          "securityanswer",
          "securityanswers",
          "privatekey",
          "passphrase",
          // Financial Information
          "creditcard",
          "creditcardnumber",
          "cardnumber",
          "cvv",
          "cvc",
          "bankaccount",
          "bankaccountnumber",
          "iban",
          "routingnumber",
          "paymentcredentials",
          "accountnumber");

  private static final Set<String> SENSITIVE_SUBSTRINGS =
      Set.of(
          "password",
          "secret",
          "token",
          "cvv",
          "privatekey",
          "creditcard",
          "bankaccount",
          "apikey",
          "authorization",
          "passport",
          "nationalid",
          "securityanswer");

  private static final Pattern BEARER_PATTERN =
      Pattern.compile("(?i)\\bBearer\\s+[A-Za-z0-9\\-._~+/]+=*");

  private static final Pattern KEY_VALUE_PATTERN =
      Pattern.compile(
          "(?i)\\b(password|confirm_?password|old_?password|new_?password|token|access_?token|refresh_?token|jwt|authorization|api_?key|secret|secret_?key|cvv|credit_?card|phone_?number|email|session_?id|otp|pin)\\s*([=:])\\s*(?!Bearer\\b)(\"[^\"]*\"|'[^']*'|[^\\s,;]+)");

  private static final TypeReference<Map<String, Object>> MAP_TYPE_REF = new TypeReference<>() {};

  private final ObjectMapper objectMapper;
  private final String maskValue;
  private final Set<String> sensitiveFields;

  @Autowired
  public SensitiveDataMasker(ObjectMapper objectMapper, AuditMaskingProperties maskingProperties) {
    this.objectMapper = objectMapper;
    this.maskValue =
        maskingProperties != null && maskingProperties.maskValue() != null
            ? maskingProperties.maskValue()
            : DEFAULT_MASK;
    Set<String> fields = new LinkedHashSet<>(DEFAULT_SENSITIVE_FIELDS);
    if (maskingProperties != null && maskingProperties.additionalFields() != null) {
      for (String customField : maskingProperties.additionalFields()) {
        String normalized = normalizeFieldName(customField);
        if (!normalized.isEmpty()) {
          fields.add(normalized);
        }
      }
    }
    this.sensitiveFields = Set.copyOf(fields);
  }

  public SensitiveDataMasker(ObjectMapper objectMapper) {
    this(objectMapper, new AuditMaskingProperties(DEFAULT_MASK, List.of()));
  }

  /**
   * Sanitizes an arbitrary object (Map, Collection, Array, Record, POJO, or JSON string) into a
   * masked {@link Map} suitable for JSONB persistence in {@code audit_logs}.
   */
  public Map<String, Object> sanitizeToMap(Object value) {
    if (value == null) {
      return null;
    }

    if (value instanceof String str) {
      String trimmed = str.trim();
      if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
        try {
          JsonNode parsed = objectMapper.readTree(trimmed);
          JsonNode masked = maskJsonNode(parsed);
          if (masked.isObject()) {
            return objectMapper.convertValue(masked, MAP_TYPE_REF);
          }
          return Map.of("items", objectMapper.convertValue(masked, List.class));
        } catch (Exception ignored) {
          return Map.of("value", sanitizeForLog(str));
        }
      }
      return Map.of("value", sanitizeForLog(str));
    }

    Object sanitized = sanitizeValue(value);
    if (sanitized instanceof Map<?, ?> map) {
      Map<String, Object> result = new LinkedHashMap<>();
      map.forEach((k, v) -> result.put(String.valueOf(k), v));
      return result;
    }

    if (sanitized instanceof Collection<?>
        || (sanitized != null && sanitized.getClass().isArray())) {
      return Map.of("items", sanitized);
    }

    try {
      JsonNode tree = objectMapper.valueToTree(sanitized);
      if (tree != null && tree.isObject()) {
        JsonNode masked = maskJsonNode(tree);
        return objectMapper.convertValue(masked, MAP_TYPE_REF);
      }
    } catch (Exception ignored) {
      // Fallback below
    }

    return Map.of("value", String.valueOf(sanitized));
  }

  /** Recursively sanitizes Maps, Collections, Arrays, JsonNodes, Strings, and POJOs. */
  public Object sanitizeValue(Object value) {
    if (value == null) {
      return null;
    }

    if (value instanceof String str) {
      return sanitizeStringValue(str);
    }

    if (value instanceof Number || value instanceof Boolean || value instanceof Character) {
      return value;
    }

    if (value instanceof Enum<?> enumVal) {
      return enumVal.name();
    }

    if (value instanceof JsonNode node) {
      return maskJsonNode(node);
    }

    if (value instanceof Map<?, ?> map) {
      Map<String, Object> sanitized = new LinkedHashMap<>();
      for (Map.Entry<?, ?> entry : map.entrySet()) {
        String key = String.valueOf(entry.getKey());
        if (isSensitiveField(key)) {
          sanitized.put(key, maskValue);
        } else {
          sanitized.put(key, sanitizeValue(entry.getValue()));
        }
      }
      return sanitized;
    }

    if (value instanceof Collection<?> collection) {
      List<Object> sanitizedList = new ArrayList<>(collection.size());
      for (Object item : collection) {
        sanitizedList.add(sanitizeValue(item));
      }
      return sanitizedList;
    }

    if (value.getClass().isArray()) {
      if (value instanceof Object[] array) {
        List<Object> sanitizedList = new ArrayList<>(array.length);
        for (Object item : array) {
          sanitizedList.add(sanitizeValue(item));
        }
        return sanitizedList;
      }
      return value;
    }

    try {
      JsonNode tree = objectMapper.valueToTree(value);
      JsonNode masked = maskJsonNode(tree);
      if (masked.isObject()) {
        return objectMapper.convertValue(masked, MAP_TYPE_REF);
      }
      if (masked.isArray()) {
        return objectMapper.convertValue(masked, List.class);
      }
      if (masked.isString()) {
        return sanitizeForLog(masked.asString());
      }
      return objectMapper.convertValue(masked, Object.class);
    } catch (Exception e) {
      return sanitizeForLog(String.valueOf(value));
    }
  }

  /** Recursively masks sensitive fields inside a Jackson {@link JsonNode}. */
  public JsonNode maskJsonNode(JsonNode node) {
    if (node == null || node.isNull()) {
      return node;
    }

    if (node.isObject()) {
      ObjectNode masked = objectMapper.createObjectNode();
      node.properties()
          .forEach(
              entry -> {
                String key = entry.getKey();
                if (isSensitiveField(key)) {
                  masked.put(key, maskValue);
                } else {
                  masked.set(key, maskJsonNode(entry.getValue()));
                }
              });
      return masked;
    }

    if (node.isArray()) {
      ArrayNode maskedArray = objectMapper.createArrayNode();
      for (JsonNode element : node) {
        maskedArray.add(maskJsonNode(element));
      }
      return maskedArray;
    }

    if (node.isString()) {
      String sanitized = sanitizeStringValue(node.asString());
      return objectMapper.getNodeFactory().stringNode(sanitized);
    }

    return node;
  }

  /**
   * Sanitizes a string for safe inclusion in system logs and MDC: prevents CRLF log injection and
   * masks Bearer tokens and inline sensitive key-value pairs.
   */
  public String sanitizeForLog(String input) {
    if (input == null) {
      return null;
    }

    // Strip CR/LF/control characters to prevent log injection
    String clean = input.replace('\r', ' ').replace('\n', ' ').replace('\t', ' ');

    // Mask Bearer tokens
    clean = BEARER_PATTERN.matcher(clean).replaceAll("Bearer " + maskValue);

    // Mask inline sensitive key=value or key: value pairs
    Matcher matcher = KEY_VALUE_PATTERN.matcher(clean);
    StringBuilder sb = new StringBuilder();
    while (matcher.find()) {
      String replacement = matcher.group(1) + matcher.group(2) + maskValue;
      matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
    }
    matcher.appendTail(sb);
    return sb.toString();
  }

  /** Checks whether a field name is sensitive (case-insensitive, ignoring separators). */
  public boolean isSensitiveField(String fieldName) {
    if (fieldName == null || fieldName.isBlank()) {
      return false;
    }
    String normalized = normalizeFieldName(fieldName);
    if (sensitiveFields.contains(normalized)) {
      return true;
    }
    for (String substring : SENSITIVE_SUBSTRINGS) {
      if (normalized.contains(substring)) {
        return true;
      }
    }
    return false;
  }

  private String sanitizeStringValue(String str) {
    if (str == null) {
      return null;
    }
    String trimmed = str.trim();
    if ((trimmed.startsWith("{") && trimmed.endsWith("}"))
        || (trimmed.startsWith("[") && trimmed.endsWith("]"))) {
      try {
        JsonNode parsed = objectMapper.readTree(trimmed);
        return objectMapper.writeValueAsString(maskJsonNode(parsed));
      } catch (Exception ignored) {
        // Not valid JSON; fall through to log sanitization
      }
    }
    return sanitizeForLog(str);
  }

  private static String normalizeFieldName(String fieldName) {
    if (fieldName == null) {
      return "";
    }
    return fieldName
        .toLowerCase(Locale.ROOT)
        .replace("_", "")
        .replace("-", "")
        .replace(" ", "")
        .trim();
  }
}
