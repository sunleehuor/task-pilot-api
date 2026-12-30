---
name: mapper
description: >-
  Guide for creating and organizing mapper classes that convert between entities
  and DTOs under modules/<module>/mapper/. Use when adding mapping logic for a module.
---

# Mapper Skill

Create mappers under `src/main/java/com/company/ecommerce/modules/<module>/mapper/`.

## Conventions

- **Package**: `com.company.ecommerce.modules.<module>.mapper`
- **Naming**: `<Module>Mapper` (e.g., `SystemAuthMapper`).
- **Design**:
  - Keep mapping logic isolated from controllers and repositories.
  - Prefer pure, null-safe mapping methods or `@Component` mappers if Spring beans are needed (MapStruct is not configured in `build.gradle`, so write explicit Java mapping methods).
  - Never map sensitive fields (e.g., `password`) into response DTOs.
- **Reference**: `src/main/java/com/company/ecommerce/modules/systemauth/mapper/SystemAuthMapper.java`.

## Checklist

1. Keep mapping methods small and single-purpose.
2. Run `.\gradlew.bat spotlessCheck` after editing.
