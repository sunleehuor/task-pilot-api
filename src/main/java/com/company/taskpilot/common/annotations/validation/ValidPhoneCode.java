package com.company.taskpilot.common.annotations.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Validates that a phone country code is in the {@code PhoneCode} whitelist. */
@Documented
@Constraint(validatedBy = PhoneCodeValidator.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPhoneCode {
  String message() default "{validation.phoneCode.unsupported}";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
