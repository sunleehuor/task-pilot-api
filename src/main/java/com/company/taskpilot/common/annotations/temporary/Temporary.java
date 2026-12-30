package com.company.taskpilot.common.annotations.temporary;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a controller class or endpoint method as temporarily closed, causing requests to fail with
 * HTTP 500.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface Temporary {

  /** Optional i18n message key or text for the temporary closure error. */
  String message() default "error.temporaryClosed";
}
