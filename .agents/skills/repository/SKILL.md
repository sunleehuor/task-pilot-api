---
name: repository
description: >-
  Guide for creating Spring Data JPA repositories under modules/<module>/repository/.
  Use when adding database query interfaces or custom lookup methods for an entity.
---

# Repository Skill

Create repositories under `src/main/java/com/company/ecommerce/modules/<module>/repository/`.

## Conventions

- **Package**: `com.company.ecommerce.modules.<module>.repository`
- **Naming**: `<Entity>Repository` extending `JpaRepository<Entity, Long>`.
- **Annotations**: Annotate the interface with `@Repository`.
- **Common Lookup Methods**:
  - `Optional<Entity> findByUuid(UUID uuid);`
  - Domain-specific lookups returning `Optional<Entity>` and `existsBy...` boolean checks.
- **Reference**: `src/main/java/com/company/ecommerce/modules/systemuser/repository/SystemUserRepository.java`.

## Checklist

1. Keep query methods declarative via Spring Data JPA method names where possible.
2. Never run destructive database commands or migrations when testing repositories.
3. Run `.\gradlew.bat spotlessCheck` after editing.
