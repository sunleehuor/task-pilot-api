---
name: service
description: >-
  Guide for implementing business logic services under modules/<module>/service/.
  Use when creating or updating @Service classes, integrating repositories,
  JWT/hash services, exceptions, and ApiResponse wrappers.
---

# Service Skill

Create service classes under `src/main/java/com/company/ecommerce/modules/<module>/service/`.

## Conventions

- **Package**: `com.company.ecommerce.modules.<module>.service`
- **Annotations**: `@Service` and `@RequiredArgsConstructor` with `private final` dependencies.
- **Exceptions**: Throw domain exceptions handled by `GlobalExceptionHandler`:
  - `ResourceNotFoundException` (404)
  - `BusinessException` (400)
  - Avoid catching `ResourceNotFoundException` / `BusinessException` and re-wrapping them into a generic `BusinessException` unless intentional, as `GlobalExceptionHandler` already maps each to its proper HTTP status.
- **Responses**: Return `ApiResponse<T>` (`ApiResponse.ok(...)`, `ApiResponse.created(...)`, `ApiResponse.fromPage(...)`).
- **Shared Utilities**: Reuse `HashService` and `JwtService` from `com.company.ecommerce.common.libs`.
- **Reference**: `src/main/java/com/company/ecommerce/modules/systemauth/service/SystemAuthService.java`.

## Checklist

1. Keep transactions explicit (`@Transactional`) on write operations.
2. Run `.\gradlew.bat spotlessCheck` after editing.
