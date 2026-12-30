package com.company.ecommerce.common.enums;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Whitelisted phone country codes supported by the application. */
@Getter
@RequiredArgsConstructor
public enum PhoneCode {
  CAMBODIA("855");

  private static final Set<String> SUPPORTED_CODES =
      Arrays.stream(values()).map(PhoneCode::getCode).collect(Collectors.toUnmodifiableSet());

  private final String code;

  public static boolean isSupported(String code) {
    return code != null && SUPPORTED_CODES.contains(code);
  }
}
