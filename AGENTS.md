# AGENTS.md

Project rules, architecture overview, and conventions for **ecommerce** (`com.company.ecommerce`).

## Tech Stack

- **Language & Build**: Java 25, Gradle (`./gradlew` / `gradlew.bat`)
- **Framework**: Spring Boot `4.2.1` (WebMVC, Data JPA, Security, Validation, Flyway)
- **Database**: PostgreSQL (`org.postgresql:postgresql`), Flyway migrations (`classpath:db/migrations`), MyBatis (`4.1.0`)
- **Auth**: Stateless JWT (`io.jsonwebtoken:jjwt-*` `0.13.0`), BCrypt password hashing
- **API Docs**: SpringDoc OpenAPI / Swagger UI (`springdoc-openapi-starter-webmvc-ui:3.2.1`, UI at `/swagger`, auto-disabled when `app.env` or active profile is `prod`/`production`)
- **Code Formatting**: Spotless (`com.diffplug.spotless` `7.0.2`) with `googleJavaFormat('1.36.1')`, `removeUnusedImports()`, `trimTrailingWhitespace()`, `endWithNewline()` on `src/**/*.java`. `check` depends on `spotlessCheck`.

## Strict Safety Rules

1. **Do NOT read `.env` or sensitive data**: Never read, print, log, or inspect `.env` or any file containing real credentials, secrets, tokens, or passwords. Use `.env.example` and `src/main/resources/application.properties` as references for configuration keys.
2. **Do NOT run destructive or database-deletion commands**: Never execute `DROP`, `TRUNCATE`, `DELETE` against databases, nor `flyway clean`, `docker volume rm`, or destructive filesystem deletes on database/data directories.
3. **Do NOT run database migrations**: Never execute Flyway migrate/repair/clean commands or start/trigger live database migrations against any environment. Only author SQL migration files under `src/main/resources/db/migrations/` when asked.

## Folder Structure

```text
.
├── .agents/
│   └── skills/                         # Project-specific Antigravity skills
│       ├── common/SKILL.md
│       ├── configurations/SKILL.md
│       ├── controller/SKILL.md
│       ├── dto/SKILL.md
│       ├── entity/SKILL.md
│       ├── flyway-migration/SKILL.md
│       ├── i18n/SKILL.md
│       ├── mapper/SKILL.md
│       ├── repository/SKILL.md
│       ├── security/SKILL.md
│       ├── seeder/SKILL.md
│       └── service/SKILL.md
├── src/
│   ├── main/
│   │   ├── java/com/company/ecommerce/
│   │   │   ├── EcommerceApplication.java
│   │   │   ├── common/                 # Shared cross-module utilities & contracts
│   │   │   │   ├── exceptions/         # BusinessException, ResourceNotFoundException, GlobalExceptionHandler
│   │   │   │   ├── i18n/               # YamlMessageSource
│   │   │   │   ├── libs/               # HashService, JwtService, MessageService
│   │   │   │   ├── responses/          # ApiResponse, ApiErrorResponse, ApiErrorResponseWriter
│   │   │   │   └── seeds/              # Seeder interface, DatabaseSeeder runner
│   │   │   ├── configurations/         # Spring @Configuration & EnvironmentPostProcessor
│   │   │   │   ├── LocaleConfig.java
│   │   │   │   ├── OpenApiConfig.java
│   │   │   │   ├── SecurityConfig.java
│   │   │   │   └── SwaggerEnvironmentPostProcessor.java
│   │   │   ├── modules/                # Feature-based domain modules
│   │   │   │   ├── systemauth/         # controller/, dto/, mapper/, service/
│   │   │   │   └── systemuser/         # entity/, repository/, seeder/
│   │   │   └── security/
│   │   │       └── handlers/           # ApiAuthenticationEntryPoint, ApiAccessDeniedHandler
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── META-INF/spring.factories
│   │       ├── db/migrations/          # Flyway versioned SQL scripts (V<n>__<desc>.sql)
│   │       └── i18n/                   # Localized YAML bundles (messages_en.yml, messages_km.yml)
│   └── test/
│       └── java/com/company/ecommerce/
├── build.gradle
├── settings.gradle
├── docker-compse-dev.yml
└── .env.example
```

## Architecture & Coding Conventions

- **Modular Package Layout**: Organize domain features under `com.company.ecommerce.modules.<module>` with subpackages as needed: `controller`, `dto`, `entity`, `mapper`, `repository`, `service`, `seeder`.
- **Standard API Responses**:
  - Success responses return `ApiResponse<T>` (`ApiResponse.ok(...)`, `ApiResponse.created(...)`, `ApiResponse.fromPage(...)`).
  - Errors are handled centrally by `GlobalExceptionHandler` and security handlers via `ApiErrorResponse` / `ApiErrorResponseWriter`.
- **DTOs**: Use Java `record` types with `jakarta.validation.constraints.*` and OpenAPI `@Schema` annotations.
- **Dependency Injection**: Prefer constructor injection via Lombok `@RequiredArgsConstructor` with `private final` fields.
- **Internationalization (i18n)**:
  - Supported locales are `en` (default) and `km`, resolved via `Accept-Language` (`LocaleConfig`).
  - Store translations in `src/main/resources/i18n/messages_en.yml` and `messages_km.yml` (keep keys in sync across both files) loaded by `YamlMessageSource`.
  - Resolve localized text via `MessageService.get(...)` using `LocaleContextHolder.getLocale()`; never hardcode a `Locale` in services or controllers.
- **Formatting & Verification**: Run `./gradlew spotlessApply` (or `.\gradlew.bat spotlessCheck` / `.\gradlew.bat test`) after Java edits to ensure Spotless Google Java Format compliance.

## Feature Completion Workflow

After implementing any new feature, always complete these 3 steps in order:

1. **Code Format**: Run `./gradlew spotlessApply` to format all Java files according to Spotless Google Java Format rules.
2. **Code Fix**: Run tests and checks (`./gradlew spotlessCheck test`) and fix any compilation, test, validation, or formatting issues.
3. **Code Review**: Review all changed/added files for correctness, project conventions, query parameter handling (SQL injection), and potential security or data leaks.
