---
name: write-specs
description: >-
  Guide for writing frontend integration specification documents under specs/.
  Use when documenting backend module APIs, DTOs, authentication, validation,
  and error handling for frontend integration.
---

# Write Specs Skill

Create frontend integration specification documents under `specs/<feature-name>-integrate.md`.

## Before Writing

Inspect the actual backend source files—never infer or guess field names, routes, or constraints:

1. **Controllers**: `modules/<module>/controller/*.java` for base `@RequestMapping`, HTTP methods, path variables, query parameters (`Pageable`, filters), and `@Public` annotations.
2. **DTOs**: `modules/<module>/dto/*.java` for exact record field names, types, nullability, and `jakarta.validation.constraints.*` / custom validation annotations.
3. **Services**: `modules/<module>/service/*.java` for business rules, duplicate checks, status codes (`ApiResponse.ok`, `ApiResponse.created`, `ApiResponse.fromPage`), and exception keys.
4. **Shared Contracts & Security**:
   - `common/responses/ApiResponse.java` & `ApiErrorResponse.java`
   - `common/exceptions/GlobalExceptionHandler.java`
   - `security/filters/JwtAuthenticationFilter.java` & `configurations/SecurityConfig.java`
   - `resources/i18n/messages_en.yml` & `configurations/LocaleConfig.java`

## Document Structure

Use the following sections in `specs/<feature-name>-integrate.md`:

1. **Overview**: Module purpose, base URL path, and which user type (`SystemUser` vs `User` vs `@Public`) can call it.
2. **Authentication & Headers**: Required headers (`Authorization: Bearer <token>`, `Content-Type: application/json`, `Accept-Language: en | km`), token login/refresh endpoints, and `401`/`403` behavior.
3. **Response & Error Envelopes**: Exact JSON shapes for `ApiResponse<T>`, `PaginationMeta` (note 0-based `currentPageIndex`), and `ApiErrorResponse`.
4. **TypeScript Models / Interfaces**: Copy-pasteable TypeScript interfaces matching the Java DTOs, noting nullable fields and date/time formats (`LocalDate` as `YYYY-MM-DD`, `Instant` as ISO-8601).
5. **Endpoints**: For each endpoint, document:
   - Method & full path
   - Path, query, or body parameters
   - Validation rules (field-level constraints and business rules)
   - Example `200`/`201` response payload
   - Error responses (`400`, `401`, `404`, etc.)
6. **Frontend Integration Notes**: Pagination defaults, sorting parameters, client-side validation tips, and state/cache updates.

## Checklist

1. Every endpoint path, HTTP method, DTO field, and validation constraint matches the Java source.
2. Nullable vs required fields are explicitly marked.
3. Both success (`ApiResponse`) and error (`ApiErrorResponse`) examples match the project's actual wrappers.
4. File is saved to `specs/<feature-name>-integrate.md`.
