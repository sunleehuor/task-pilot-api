---
name: seeder
description: >-
  Guide for creating idempotent database seeders implementing Seeder under
  modules/<module>/seeder/. Use when adding initial or reference data seeders.
---

# Seeder Skill

Create database seeders under `src/main/java/com/company/ecommerce/modules/<module>/seeder/`.

## Conventions

- **Package**: `com.company.ecommerce.modules.<module>.seeder`
- **Interface**: Implement `com.company.ecommerce.common.seeds.Seeder`.
- **Annotations**:
  - `@Component`
  - `@RequiredArgsConstructor`
  - `@Order(<n>)` to control execution order when multiple seeders exist
  - `@Transactional` (`jakarta.transaction.Transactional`) on `seed()`
- **Idempotency**: Always check existence (e.g., `existsBy...`) before inserting so repeated runs do not duplicate data or fail unique constraints.
- **Execution Control**: `DatabaseSeeder` runs all `Seeder` beans on startup only when `app.seeder.enabled=true`.
- **References**:
  - `src/main/java/com/company/ecommerce/common/seeds/Seeder.java`
  - `src/main/java/com/company/ecommerce/common/seeds/DatabaseSeeder.java`
  - `src/main/java/com/company/ecommerce/modules/systemuser/seeder/SystemUserSeeder.java`

## Checklist

1. Never hardcode real production credentials; inject configurable values via `@Value` or properties.
2. Never run destructive deletes in seeders.
3. Run `.\gradlew.bat spotlessCheck` after editing.
