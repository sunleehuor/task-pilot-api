package com.company.ecommerce.security.matchers;

import com.company.ecommerce.common.annotations.security.Public;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.server.PathContainer;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

/**
 * Matches incoming requests against controller classes or handler methods annotated with {@link
 * Public}.
 */
@Component
@RequiredArgsConstructor
public class PublicEndpointRequestMatcher implements RequestMatcher {

  private final ApplicationContext applicationContext;

  private final PathPatternParser patternParser = PathPatternParser.defaultInstance;
  private volatile List<PublicRoute> cachedRoutes;

  @Override
  public boolean matches(@NonNull HttpServletRequest request) {
    String requestPath = resolveApplicationPath(request);
    PathContainer pathContainer = PathContainer.parsePath(requestPath);
    String httpMethod = request.getMethod();

    for (PublicRoute route : getPublicRoutes()) {
      if (!route.matchesMethod(httpMethod)) {
        continue;
      }
      if (route.pattern().matches(pathContainer)) {
        return true;
      }
    }
    return false;
  }

  private List<PublicRoute> getPublicRoutes() {
    List<PublicRoute> routes = cachedRoutes;
    if (routes != null) {
      return routes;
    }
    synchronized (this) {
      if (cachedRoutes != null) {
        return cachedRoutes;
      }
      RequestMappingHandlerMapping mapping =
          applicationContext.containsBean("requestMappingHandlerMapping")
              ? applicationContext.getBean(
                  "requestMappingHandlerMapping", RequestMappingHandlerMapping.class)
              : applicationContext
                  .getBeanProvider(RequestMappingHandlerMapping.class)
                  .getIfAvailable();
      if (mapping == null) {
        return List.of();
      }
      List<PublicRoute> discovered = new ArrayList<>();
      for (Map.Entry<RequestMappingInfo, HandlerMethod> entry :
          mapping.getHandlerMethods().entrySet()) {
        HandlerMethod handlerMethod = entry.getValue();
        if (!isPublicHandler(handlerMethod)) {
          continue;
        }
        RequestMappingInfo info = entry.getKey();
        Set<RequestMethod> methods = info.getMethodsCondition().getMethods();
        for (String pattern : info.getPatternValues()) {
          discovered.add(new PublicRoute(patternParser.parse(pattern), methods));
        }
      }
      cachedRoutes = List.copyOf(discovered);
      return cachedRoutes;
    }
  }

  private boolean isPublicHandler(HandlerMethod handlerMethod) {
    return AnnotatedElementUtils.hasAnnotation(handlerMethod.getMethod(), Public.class)
        || AnnotatedElementUtils.hasAnnotation(handlerMethod.getBeanType(), Public.class);
  }

  private String resolveApplicationPath(HttpServletRequest request) {
    String uri = request.getRequestURI();
    String contextPath = request.getContextPath();
    if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
      return uri.substring(contextPath.length());
    }
    return uri;
  }

  private record PublicRoute(PathPattern pattern, Set<RequestMethod> methods) {
    boolean matchesMethod(String httpMethod) {
      if (methods.isEmpty()) {
        return true;
      }
      return methods.stream().anyMatch(method -> method.name().equalsIgnoreCase(httpMethod));
    }
  }
}
