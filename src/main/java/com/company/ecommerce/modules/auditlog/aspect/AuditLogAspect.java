package com.company.ecommerce.modules.auditlog.aspect;

import com.company.ecommerce.modules.auditlog.dto.AuditEvent;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.StandardReflectionParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

/**
 * Spring AOP aspect that intercepts {@link Auditable} methods and records sanitized audit events.
 */
@Aspect
@Component
@RequiredArgsConstructor
public class AuditLogAspect {

  private static final ExpressionParser SPEL_PARSER = new SpelExpressionParser();
  private static final StandardReflectionParameterNameDiscoverer PARAM_NAME_DISCOVERER =
      new StandardReflectionParameterNameDiscoverer();

  private final AuditLogService auditLogService;

  @Around("@annotation(auditable)")
  public Object aroundAuditable(ProceedingJoinPoint joinPoint, Auditable auditable)
      throws Throwable {
    Object result = joinPoint.proceed();

    MethodSignature signature = (MethodSignature) joinPoint.getSignature();
    Method method = signature.getMethod();
    String[] paramNames = resolveParameterNames(method, signature.getParameterNames());
    Object[] args = joinPoint.getArgs();

    String entityId = evaluateEntityId(auditable.entityId(), paramNames, args, result);
    String entityType =
        auditable.entityType().isBlank() ? auditable.module().name() : auditable.entityType();
    String description =
        auditable.description().isBlank()
            ? auditable.action().name() + " " + entityType
            : auditable.description();

    Map<String, Object> capturedArgs = extractSafeArguments(paramNames, args);

    AuditEvent event =
        AuditEvent.builder()
            .action(auditable.action())
            .module(auditable.module())
            .entityType(entityType)
            .entityId(entityId)
            .description(description)
            .newValue(capturedArgs.isEmpty() ? null : capturedArgs)
            .critical(auditable.critical())
            .build();

    auditLogService.log(event);
    return result;
  }

  private String[] resolveParameterNames(Method method, String[] fallbackNames) {
    String[] discovered = PARAM_NAME_DISCOVERER.getParameterNames(method);
    return discovered != null ? discovered : fallbackNames;
  }

  private String evaluateEntityId(
      String expression, String[] paramNames, Object[] args, Object result) {
    if (expression == null || expression.isBlank()) {
      return null;
    }
    try {
      EvaluationContext context = new StandardEvaluationContext();
      if (paramNames != null && args != null) {
        for (int i = 0; i < Math.min(paramNames.length, args.length); i++) {
          context.setVariable(paramNames[i], args[i]);
        }
      }
      context.setVariable("result", result);
      Object evaluated = SPEL_PARSER.parseExpression(expression).getValue(context);
      return evaluated != null ? String.valueOf(evaluated) : null;
    } catch (Exception ignored) {
      return null;
    }
  }

  private Map<String, Object> extractSafeArguments(String[] paramNames, Object[] args) {
    Map<String, Object> safeArgs = new LinkedHashMap<>();
    if (args == null) {
      return safeArgs;
    }
    for (int i = 0; i < args.length; i++) {
      Object arg = args[i];
      if (arg == null || arg instanceof ServletRequest || arg instanceof ServletResponse) {
        continue;
      }
      String name =
          paramNames != null && i < paramNames.length && paramNames[i] != null
              ? paramNames[i]
              : "arg" + i;
      safeArgs.put(name, arg);
    }
    return safeArgs;
  }
}
