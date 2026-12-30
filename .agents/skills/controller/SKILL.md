---
name: controller
description: >-
  Guide for creating REST controllers under modules/<module>/controller/.
  Use when adding API endpoints, request validation, OpenAPI annotations,
  and ApiResponse return types.
---

# Controller Skill

Create REST controllers under `src/main/java/com/company/ecommerce/modules/<module>/controller/`.

## Conventions

- **Package**: `com.company.ecommerce.modules.<module>.controller`
- **Annotations**:
  - `@RestController`
  - `@RequestMapping("/api/v1/<kebab-case-resource>")`
  - `@RequiredArgsConstructor`
  - `@Tag(name = "...", description = "...")` for Swagger/OpenAPI grouping
- **Endpoints**:
  - Validate request bodies with `@Valid @RequestBody`.
  - Document endpoints with `@Operation(...)` and `@ApiResponses(...)` (using `@io.swagger.v3.oas.annotations.responses.ApiResponse` to avoid name collision with `com.company.ecommerce.common.responses.ApiResponse`), referencing `ApiErrorResponse.class` for error schemas.
  - Return `com.company.ecommerce.common.responses.ApiResponse<T>`.
- **Reference**: `src/main/java/com/company/ecommerce/modules/systemauth/controller/SystemAuthController.java`.

## Checklist

1. Keep controllers thin; delegate all business logic to the module's `@Service`.
2. If the endpoint should be public, annotate the controller class or handler method with `@Public` (`com.company.ecommerce.common.annotations.security.Public`); otherwise it requires JWT auth by default.
3. Run `./gradlew spotlessApply` and `./gradlew spotlessCheck` after editing.
