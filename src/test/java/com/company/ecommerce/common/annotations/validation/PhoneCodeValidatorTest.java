package com.company.ecommerce.common.annotations.validation;

import static org.assertj.core.api.Assertions.assertThat;

import com.company.ecommerce.common.enums.PhoneCode;
import org.junit.jupiter.api.Test;

class PhoneCodeValidatorTest {

  private final PhoneCodeValidator validator = new PhoneCodeValidator();

  @Test
  void acceptsSupportedPhoneCodesAndDelegatesBlankToNotBlank() {
    assertThat(PhoneCode.isSupported("855")).isTrue();
    assertThat(validator.isValid("855", null)).isTrue();
    assertThat(validator.isValid(null, null)).isTrue();
    assertThat(validator.isValid("", null)).isTrue();
  }

  @Test
  void rejectsUnsupportedPhoneCodes() {
    assertThat(PhoneCode.isSupported("66")).isFalse();
    assertThat(validator.isValid("66", null)).isFalse();
    assertThat(validator.isValid("84", null)).isFalse();
  }
}
