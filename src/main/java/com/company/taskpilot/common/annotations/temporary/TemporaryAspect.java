package com.company.taskpilot.common.annotations.temporary;

import com.company.taskpilot.common.exceptions.TemporaryClosedException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;

/** Intercepts methods or classes annotated with {@link Temporary} and rejects execution. */
@Aspect
@Component
public class TemporaryAspect {

  @Around(
      "@within(com.company.taskpilot.common.annotations.temporary.Temporary)"
          + " || @annotation(com.company.taskpilot.common.annotations.temporary.Temporary)")
  public Object rejectTemporary(ProceedingJoinPoint joinPoint) {
    Temporary annotation = resolveAnnotation(joinPoint);
    String messageKey = annotation != null ? annotation.message() : "error.temporaryClosed";
    throw new TemporaryClosedException(messageKey);
  }

  private Temporary resolveAnnotation(ProceedingJoinPoint joinPoint) {
    if (joinPoint.getSignature() instanceof MethodSignature methodSignature) {
      Temporary methodAnnotation =
          AnnotatedElementUtils.findMergedAnnotation(methodSignature.getMethod(), Temporary.class);
      if (methodAnnotation != null) {
        return methodAnnotation;
      }
    }
    return AnnotatedElementUtils.findMergedAnnotation(
        joinPoint.getTarget().getClass(), Temporary.class);
  }
}
