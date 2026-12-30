---
name: configurations
description: >-
  Guide for Spring @Configuration classes and EnvironmentPostProcessors under
  com.company.ecommerce.configurations. Use when modifying OpenAPI/Swagger,
  security beans, CORS, or environment-based configuration.
---

# Configurations Skill

Application-wide configuration classes live under `src/main/java/com/company/ecommerce/configurations/`:

- `OpenApiConfig.java`: Configures OpenAPI metadata and `bearerAuth` JWT security scheme; enabled when `springdoc.swagger-ui.enabled` is `true` (default `matchIfMissing = true`).
- `SecurityConfig.java`: Configures stateless `SecurityFilterChain` with `PublicEndpointRequestMatcher` (`@Public` endpoints) and `JwtAuthenticationFilter`, plus `static @Bean` `PasswordEncoder` (`BCryptPasswordEncoder`) and `SecretKey` (`Keys.hmacShaKeyFor(...)`).
- `SwaggerEnvironmentPostProcessor.java`: Registered in `src/main/resources/META-INF/spring.factories`; disables SpringDoc/Swagger automatically when `app.env` (`APP_ENV`) or an active Spring profile is `prod` or `production`.

## Conventions

- **Property Injection**: Bind configuration via `@Value` or `@ConfigurationProperties` referencing keys defined in `application.properties` and `.env.example`.
- **EnvironmentPostProcessor**: Register any new `EnvironmentPostProcessor` in `src/main/resources/META-INF/spring.factories`.

## Checklist

1. Never read `.env` directly; use `.env.example` and `application.properties` to verify property names.
2. Ensure production guards (like `SwaggerEnvironmentPostProcessor`) remain intact.
3. Run `.\gradlew.bat spotlessCheck` after editing.
