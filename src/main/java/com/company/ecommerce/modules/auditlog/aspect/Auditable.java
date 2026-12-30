package com.company.ecommerce.modules.auditlog.aspect;

import com.company.ecommerce.modules.auditlog.enums.AuditAction;
import com.company.ecommerce.modules.auditlog.enums.AuditModule;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declaratively records an audit log entry upon successful execution of the annotated method.
 *
 * <p>Supports SpEL expressions for {@code entityId} (with method parameters and {@code #result}
 * available in the evaluation context).
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Auditable {

  AuditAction action();

  AuditModule module();

  String entityType() default "";

  /**
   * Optional SpEL expression resolving the target entity ID (e.g., {@code "#uuid"} or {@code
   * "#result.data().uuid()"}).
   */
  String entityId() default "";

  String description() default "";

  /** Whether audit persistence failure should roll back the surrounding transaction. */
  boolean critical() default true;
}
