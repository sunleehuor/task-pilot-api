---
name: common
description: >-
  Guide for working with shared cross-module utilities, exceptions, responses,
  and seeding contracts under com.company.ecommerce.common. Use when adding
  shared helpers, exception types, or response wrappers.
---

# Common Skill

Shared cross-module code lives under `src/main/java/com/company/ecommerce/common/`:

- `exceptions/`: `BusinessException`, `ResourceNotFoundException`, `GlobalExceptionHandler`
- `libs/`: `HashService`, `JwtService`
- `responses/`: `ApiResponse`, `ApiErrorResponse`, `ApiErrorResponseWriter`
- `seeds/`: `Seeder`, `DatabaseSeeder`

## Conventions

- **Exceptions**: Add new domain exceptions in `common/exceptions/` and register `@ExceptionHandler` methods in `GlobalExceptionHandler` returning `ResponseEntity<ApiErrorResponse>`.
- **Responses**: Reuse `ApiResponse` (`ok`, `created`, `fromPage`, `of`) for all success payloads and `ApiErrorResponse` / `ApiErrorResponseWriter` for errors (note `ApiErrorResponseWriter` uses `tools.jackson.databind.ObjectMapper`).
- **Libraries**: Place stateless, reusable technical services (crypto, tokens, etc.) in `common/libs/` as `@Service` beans.
- **Seeders**: All module seeders must implement `common/seeds/Seeder`.

## Checklist

1. Check if an existing helper in `common/` already solves the need before creating a new one.
2. Keep `common/` free of module-specific business logic.
3. Run `.\gradlew.bat spotlessCheck` after editing.
