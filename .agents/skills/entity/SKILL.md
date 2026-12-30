---
name: entity
description: >-
  Guide for creating and updating JPA @Entity classes in this Spring Boot project.
  Use when adding a new database entity, modifying columns/relationships, or
  aligning entities with Flyway migrations under modules/<module>/entity/.
---

# Entity Skill

Create JPA entities under `src/main/java/com/company/ecommerce/modules/<module>/entity/`.

## Conventions

- **Package**: `com.company.ecommerce.modules.<module>.entity`
- **Annotations**: Use `@Entity`, `@Table(name = "<snake_case_plural>")`, and Lombok `@Getter` / `@Setter` (avoid `@Data` on JPA entities).
- **Primary Key & Public UUID**: Follow `SystemUser` pattern:
  - `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;`
  - `@Column(name = "uuid", nullable = false, unique = true, updatable = false, insertable = false) private UUID uuid;` (DB default `gen_random_uuid()`).
- **Columns**: Use explicit `@Column(...)` constraints (`nullable`, `unique`, `length`) matching the Flyway SQL schema.
- **Reference**: `src/main/java/com/company/ecommerce/modules/systemuser/entity/SystemUser.java`.

## Checklist

1. Ensure a matching Flyway migration exists or is created in `src/main/resources/db/migrations/` (never run migrations directly).
2. Keep `spring.jpa.hibernate.ddl-auto` expectations in mind (`none` in `.env.example`, `update` default in `application.properties`).
3. Run `.\gradlew.bat spotlessCheck` to verify Google Java Format compliance.
