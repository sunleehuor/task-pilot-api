---
name: security
description: >-
  Guide for Spring Security, JWT authentication, and security error handlers under
  com.company.ecommerce.security and SecurityConfig. Use when adding JWT filters,
  updating public/protected routes, or customizing 401/403 responses.
---

# Security Skill

Security components span:
- `src/main/java/com/company/ecommerce/configurations/SecurityConfig.java`
- `src/main/java/com/company/ecommerce/security/filters/JwtAuthenticationFilter.java`
- `src/main/java/com/company/ecommerce/security/matchers/PublicEndpointRequestMatcher.java`
- `src/main/java/com/company/ecommerce/security/handlers/ApiAuthenticationEntryPoint.java` (401)
- `src/main/java/com/company/ecommerce/security/handlers/ApiAccessDeniedHandler.java` (403)
- `src/main/java/com/company/ecommerce/common/annotations/security/Public.java`
- `src/main/java/com/company/ecommerce/common/libs/JwtService.java`
- `src/main/java/com/company/ecommerce/common/libs/HashService.java`

## Conventions

- **Stateless API**: CSRF, `formLogin`, `httpBasic`, and `logout` are disabled; `SessionCreationPolicy.STATELESS` is enforced.
- **Public Routes**: Annotate controller classes or handler methods with `@Public` (`com.company.ecommerce.common.annotations.security.Public`). `PublicEndpointRequestMatcher` dynamically matches `@Public` routes, alongside `/actuator/health`, `HttpMethod.OPTIONS /**`, and Swagger paths (when `swaggerEnabled` is true). All other requests require JWT authentication.
- **JWT Filter**: `JwtAuthenticationFilter` skips `@Public` routes (`shouldNotFilter`), verifies `isAccessTokenValid` (not refresh tokens) and `systemUser.isEnabled()`, and sets `SecurityContextHolder`. Keep `passwordEncoder()` and `jwtSecretKey()` as `static @Bean` methods in `SecurityConfig` to avoid circular dependencies.
- **Error Handling**: 401 and 403 responses must delegate to `ApiErrorResponseWriter` so clients receive standard `ApiErrorResponse` JSON.
- **JWT**: `JwtService` stores `type` claim (`access` or `refresh`) and `sub` as the user's `UUID`, signed with the `SecretKey` bean from `jwt.secret`.

## Checklist

1. Never log or expose `jwt.secret`, raw passwords, or `.env` values.
2. When adding a JWT authentication filter, verify `isAccessTokenValid` (not refresh tokens) before setting `SecurityContextHolder`.
3. Run `.\gradlew.bat spotlessCheck` after editing.
