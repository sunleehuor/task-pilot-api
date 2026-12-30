package com.company.taskpilot.common.annotations.validation;

import com.company.taskpilot.common.enums.PhoneCode;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** Constraint validator checking phone country codes against {@link PhoneCode}. */
public class PhoneCodeValidator implements ConstraintValidator<ValidPhoneCode, String> {

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    if (value == null || value.isBlank()) {
      return true;
    }
    return PhoneCode.isSupported(value);
  }
}
