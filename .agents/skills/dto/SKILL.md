---
name: dto
description: >-
  Guide for creating request and response DTOs in this Spring Boot project.
  Use when adding or updating API payload records under modules/<module>/dto/.
---

# DTO Skill

Create request and response DTOs under `src/main/java/com/company/ecommerce/modules/<module>/dto/`.

## Conventions

- **Package**: `com.company.ecommerce.modules.<module>.dto`
- **Type**: Use Java `record` for immutable request/response DTOs.
- **Naming**: `<Entity><Action>RequestDto` and `<Entity><Action>ResponseDto` (e.g., `SystemUserLoginRequestDto`, `SystemUserLoginResponseDto`).
- **OpenAPI**: Annotate the record and its components with `@Schema(description = "...", example = "...")` from `io.swagger.v3.oas.annotations.media.Schema`.
- **Validation**: Annotate request DTO components with `jakarta.validation.constraints.*` (`@NotBlank`, `@NotNull`, `@Size`, etc.) with clear error messages.
- **References**:
  - `src/main/java/com/company/ecommerce/modules/systemauth/dto/SystemUserLoginRequestDto.java`
  - `src/main/java/com/company/ecommerce/modules/systemauth/dto/SystemUserLoginResponseDto.java`

## Checklist

1. Never expose entity classes or sensitive fields (e.g., `password`) directly in response DTOs.
2. Run `.\gradlew.bat spotlessCheck` after editing.
