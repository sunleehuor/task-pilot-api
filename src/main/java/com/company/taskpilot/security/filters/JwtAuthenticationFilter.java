package com.company.taskpilot.security.filters;

import com.company.taskpilot.common.libs.JwtService;
import com.company.taskpilot.modules.role.entity.Permission;
import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import com.company.taskpilot.modules.systemuser.repository.SystemUserRepository;
import com.company.taskpilot.modules.user.entity.User;
import com.company.taskpilot.modules.user.repository.UserRepository;
import com.company.taskpilot.security.matchers.PublicEndpointRequestMatcher;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.PathContainer;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

/**
 * Authenticates Bearer JWT access tokens using system keys for {@code /api/{version}/system/**} and
 * user keys for all other protected endpoints, skipping {@code @Public} routes.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private static final String BEARER_PREFIX = "Bearer ";
  private static final String SYSTEM_ACCESS_TOKEN_COOKIE = "access_token";
  private static final PathPattern SYSTEM_PATH_PATTERN =
      PathPatternParser.defaultInstance.parse("/api/*/system/**");
  private static final PathPattern AUDIT_LOG_PATH_PATTERN =
      PathPatternParser.defaultInstance.parse("/api/*/audit-logs/**");

  private final JwtService jwtService;
  private final SystemUserRepository systemUserRepository;
  private final UserRepository userRepository;
  private final PublicEndpointRequestMatcher publicEndpointRequestMatcher;

  @Value("${system_user_jwt_from_server:false}")
  private boolean systemUserJwtFromServer;

  @Override
  protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
    return publicEndpointRequestMatcher.matches(request);
  }

  @Override
  protected void doFilterInternal(
      @NonNull HttpServletRequest request,
      @NonNull HttpServletResponse response,
      @NonNull FilterChain filterChain)
      throws ServletException, IOException {

    String applicationPath = resolveApplicationPath(request);
    PathContainer pathContainer = PathContainer.parsePath(applicationPath);
    boolean isSystemPath =
        SYSTEM_PATH_PATTERN.matches(pathContainer) || AUDIT_LOG_PATH_PATTERN.matches(pathContainer);
    String token = resolveToken(request, isSystemPath);
    if (token == null || token.isEmpty()) {
      filterChain.doFilter(request, response);
      return;
    }

    try {
      if (SecurityContextHolder.getContext().getAuthentication() == null) {
        if (isSystemPath) {
          authenticateSystemUser(token, request);
        } else {
          authenticateUser(token, request);
        }
      }
    } catch (JwtException | IllegalArgumentException ignored) {
      SecurityContextHolder.clearContext();
    }

    filterChain.doFilter(request, response);
  }

  private String resolveToken(HttpServletRequest request, boolean isSystemPath) {
    String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
    if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
      return authHeader.substring(BEARER_PREFIX.length()).trim();
    }
    if (isSystemPath && systemUserJwtFromServer && request.getCookies() != null) {
      for (Cookie cookie : request.getCookies()) {
        if (SYSTEM_ACCESS_TOKEN_COOKIE.equals(cookie.getName())) {
          return cookie.getValue();
        }
      }
    }
    return null;
  }

  private void authenticateSystemUser(String token, HttpServletRequest request) {
    UUID uuid = jwtService.extractSystemAccessUuid(token);
    if (uuid == null) {
      return;
    }
    SystemUser systemUser = systemUserRepository.findByUuid(uuid).orElse(null);
    if (systemUser != null
        && systemUser.isEnabled()
        && jwtService.isSystemAccessTokenValid(token, uuid)) {
      List<SimpleGrantedAuthority> authorities = buildSystemUserAuthorities(systemUser);
      setAuthentication(systemUser, authorities, request);
    }
  }

  private List<SimpleGrantedAuthority> buildSystemUserAuthorities(SystemUser systemUser) {
    List<SimpleGrantedAuthority> authorities = new ArrayList<>();
    authorities.add(new SimpleGrantedAuthority("ROLE_SYSTEM_USER"));
    if (systemUser.isAdmin()) {
      authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }
    if (systemUser.getRole() != null && systemUser.getRole().getPermissions() != null) {
      for (Permission permission : systemUser.getRole().getPermissions()) {
        authorities.add(
            new SimpleGrantedAuthority(permission.getResource() + ":" + permission.getAction()));
      }
    }
    return authorities;
  }

  private void authenticateUser(String token, HttpServletRequest request) {
    UUID uuid = jwtService.extractUserAccessUuid(token);
    if (uuid == null) {
      return;
    }
    User user = userRepository.findByUuid(uuid).orElse(null);
    if (user != null && user.isEnabled() && jwtService.isUserAccessTokenValid(token, uuid)) {
      setAuthentication(user, List.of(new SimpleGrantedAuthority("ROLE_USER")), request);
    }
  }

  private void setAuthentication(
      Object principal, List<SimpleGrantedAuthority> authorities, HttpServletRequest request) {
    UsernamePasswordAuthenticationToken authentication =
        new UsernamePasswordAuthenticationToken(principal, null, authorities);
    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
    SecurityContextHolder.getContext().setAuthentication(authentication);
  }

  private String resolveApplicationPath(HttpServletRequest request) {
    String uri = request.getRequestURI();
    String contextPath = request.getContextPath();
    if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
      return uri.substring(contextPath.length());
    }
    return uri;
  }
}
