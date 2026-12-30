# Ecommerce Backend

Spring Boot REST API backend for an e-commerce platform (`com.company.ecommerce`), featuring modular domain packages, stateless dual-context JWT authentication (customer users vs. system users), role-based access control (RBAC), Flyway database migrations, OpenAPI/Swagger documentation, and English/Khmer internationalization (`en`, `km`).

## Tech Stack

- **Language & Build**: Java 25, Gradle (`./gradlew`)
- **Framework**: Spring Boot `4.2.1` (WebMVC, Data JPA, Security, Validation, Flyway)
- **Database**: PostgreSQL, Flyway (`classpath:db/migrations`), MyBatis (`4.1.0`)
- **Authentication**: Stateless JWT (`io.jsonwebtoken:jjwt-*` `0.13.0`), BCrypt password hashing
- **API Documentation**: SpringDoc OpenAPI / Swagger UI (`3.2.1`, served at `/swagger`, auto-disabled when `app.env` or active Spring profile is `prod`/`production`)
- **Formatting**: Spotless (`7.0.2`) with Google Java Format (`1.36.1`)

## Getting Started

### 1. Environment Configuration

Copy `.env.example` to `.env` and fill in your local values (database credentials, JWT secrets, default superadmin credentials):

```bash
cp .env.example .env
```

Key configuration properties (loaded via `src/main/resources/application.properties`):
- `SERVER_PORT` (default `8080`)
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
- `DDL_AUTO`, `SHOW_SQL`
- `APP_ENV` (default `dev`), `APP_USERNAME`, `APP_PASSWORD` (used by `SystemUserSeeder` for the default admin)
- `JWT_SYSTEM_*` and `JWT_USER_*` secrets and expiration durations
- `SYSTEM_USER_JWT_FROM_SERVER` (`false` by default; when `true`, system auth sets `HttpOnly` cookies `access_token` and `refresh_token`)

### 2. Local PostgreSQL (Docker)

```bash
docker compose -f docker-compse-dev.yml up -d
```

### 3. Run & Verify

```bash
# Run the application
./gradlew bootRun

# Format Java code with Spotless
./gradlew spotlessApply

# Run Spotless check and unit/integration tests
./gradlew spotlessCheck test
```

When running in non-production environments, Swagger UI is available at `http://localhost:8080/swagger`.

---

## Project Folder Structure

```text
.
├── .agents/
│   └── skills/                         # Project-specific AI agent skill guides
├── specs/                              # Frontend API integration specification documents
├── src/
│   ├── main/
│   │   ├── java/com/company/ecommerce/
│   │   │   ├── EcommerceApplication.java
│   │   │   ├── common/                 # Shared cross-module utilities, responses, i18n, seeding
│   │   │   │   ├── annotations/        # Custom annotations (@Public, @CurrentLanguage, @ValidPhoneCode)
│   │   │   │   ├── enums/              # Shared enums (PhoneCode)
│   │   │   │   ├── exceptions/         # BusinessException, ResourceNotFoundException, GlobalExceptionHandler
│   │   │   │   ├── i18n/               # YamlMessageSource
│   │   │   │   ├── libs/               # HashService, JwtService, MessageService
│   │   │   │   ├── responses/          # ApiResponse, ApiErrorResponse, ApiErrorResponseWriter
│   │   │   │   └── seeds/              # Seeder interface and DatabaseSeeder runner
│   │   │   ├── configurations/         # Spring @Configuration classes & EnvironmentPostProcessor
│   │   │   ├── modules/                # Feature-based domain modules
│   │   │   │   ├── auth/               # Customer/user authentication & profile
│   │   │   │   ├── enduser/            # End-user self-service profile & password
│   │   │   │   ├── role/               # Roles & permissions (RBAC)
│   │   │   │   ├── systemauth/         # System/admin authentication & profile
│   │   │   │   ├── systemuser/         # System user management & seeding
│   │   │   │   └── user/               # Customer user management (admin-facing)
│   │   │   └── security/               # JWT filter, public endpoint matcher, 401/403 handlers
│   │   └── resources/
│   │       ├── application.properties  # Main application configuration
│   │       ├── META-INF/spring.factories
│   │       ├── db/migrations/          # Flyway versioned SQL migrations (V1..V6)
│   │       └── i18n/                   # Localized YAML message bundles (en, km)
│   └── test/
│       └── java/com/company/ecommerce/ # Unit, WebMVC security, and service tests
├── build.gradle
├── settings.gradle
├── docker-compse-dev.yml
└── .env.example
```

---

## Core Packages & Top-Level Folders

### `com.company.ecommerce.common`
Shared cross-module building blocks:
- **`annotations/`**:
  - `security/Public.java`: Marks controller classes or handler methods as publicly accessible without JWT authentication.
  - `language/CurrentLanguage.java` & `LanguageArgumentResolver.java`: Resolves the active request locale for controller parameters.
  - `validation/ValidPhoneCode.java` & `PhoneCodeValidator.java`: Bean Validation constraint for supported phone country codes (`PhoneCode`).
- **`enums/`**: Shared domain enums such as `PhoneCode`.
- **`exceptions/`**: `BusinessException`, `ResourceNotFoundException`, and `GlobalExceptionHandler` for centralized exception-to-HTTP error mapping.
- **`i18n/`**: `YamlMessageSource` for loading nested YAML translation files.
- **`libs/`**:
  - `JwtService`: Generates and validates separate access/refresh JWTs for system users and customer users.
  - `HashService`: Password hashing and verification wrapper.
  - `MessageService`: Resolves localized messages using `LocaleContextHolder.getLocale()`.
- **`responses/`**: `ApiResponse<T>` (`ok`, `created`, `fromPage`), `ApiErrorResponse`, and `ApiErrorResponseWriter` for consistent JSON envelopes.
- **`seeds/`**: `Seeder` contract and `DatabaseSeeder` (`CommandLineRunner` active when `app.seeder.enabled=true`).

### `com.company.ecommerce.configurations`
Spring Boot configuration classes:
- `SecurityConfig`: Stateless security filter chain, BCrypt `PasswordEncoder`, public route matching, Swagger/actuator access, and 401/403 handlers.
- `JwtProperties`: Binds `jwt.system.*` and `jwt.user.*` configuration properties.
- `OpenApiConfig`: Configures Swagger/OpenAPI `bearerAuth` security scheme and `Accept-Language` header parameter (`en`, `km`).
- `SwaggerEnvironmentPostProcessor`: Automatically disables Swagger UI in `prod`/`production` environments (registered via `META-INF/spring.factories`).
- `LocaleConfig` & `WebConfig`: Configures locale resolution (`en` default, `km` supported) and MVC argument resolvers.
- `CorsConfig`: Configures Cross-Origin Resource Sharing rules.

### `com.company.ecommerce.security`
Request-level security components:
- **`filters/JwtAuthenticationFilter`**: `OncePerRequestFilter` that skips `@Public` routes and authenticates Bearer JWTs (or `access_token` cookies for system routes when `system_user_jwt_from_server=true`). Uses system JWT keys for `/api/*/system/**` and user JWT keys for all other protected endpoints.
- **`matchers/PublicEndpointRequestMatcher`**: Inspects Spring MVC handler mappings for `@Public` annotations.
- **`handlers/`**: `ApiAuthenticationEntryPoint` (401) and `ApiAccessDeniedHandler` (403) returning structured `ApiErrorResponse` JSON.

### `src/main/resources`
- **`db/migrations/`**: Flyway SQL migrations:
  - `V1__create_system_user.sql`: Creates `system_users` table.
  - `V2__create_users.sql` & `V3__users_new_field_name.sql`: Creates `users` table and adds user profile fields.
  - `V4__add_is_admin_to_system_users.sql`: Adds `is_admin` flag to `system_users`.
  - `V5__create_roles_and_permissions.sql`: Creates `roles`, `permissions`, and `role_permissions` tables.
  - `V6__add_role_to_system_users.sql`: Links `system_users` to `roles`.
- **`i18n/`**: `messages_en.yml` (English) and `messages_km.yml` (Khmer) translation bundles.

### `specs/` & `.agents/skills/`
- **`specs/`**: Frontend integration specifications documenting request/response payloads, auth flows, validation rules, and error formats for each module.
- **`.agents/skills/`**: Project conventions and implementation guides for entities, DTOs, mappers, repositories, services, controllers, Flyway migrations, seeders, i18n, and security.

---

## Feature Modules (`com.company.ecommerce.modules`)

Each domain module follows a layered structure (`controller/`, `dto/`, `entity/`, `mapper/`, `repository/`, `service/`, and optionally `enums/`, `seeder/`).

### 1. `auth` — Customer Authentication
Handles customer/end-user authentication and profile retrieval using user JWT secrets.
- **Base path**: `/api/v1/auth`
- **Endpoints**:
  - `POST /login` (`@Public`) — Authenticates with phone code, phone number, and password; returns access & refresh tokens.
  - `POST /register` (`@Public`) — Registers a new user and returns JWT tokens.
  - `POST /refresh` (`@Public`) — Refreshes user access & refresh tokens.
  - `GET /me` — Returns the authenticated user's profile.

### 2. `enduser` — End User Self-Service
Handles authenticated end-user self-service profile updates and password changes.
- **Base path**: `/api/v1/end-user`
- **Endpoints**:
  - `PATCH /password` — Changes the authenticated end user's password after verifying the old password.
  - `PUT /profile` — Updates the authenticated end user's name and date of birth.

### 3. `systemauth` — System User Authentication
Handles back-office/admin user authentication using system JWT secrets. Supports both JSON token responses and optional `HttpOnly` cookie delivery (`system_user_jwt_from_server=true`).
- **Base path**: `/api/v1/system/auth`
- **Endpoints**:
  - `POST /login` (`@Public`) — Authenticates with username and password; returns tokens or sets `access_token` / `refresh_token` cookies.
  - `POST /refresh` (`@Public`) — Validates a refresh token (from body or cookie) and issues new tokens.
  - `GET /me` — Returns the authenticated system user's profile.

### 4. `systemuser` — System User Management
Manages back-office `SystemUser` accounts, role assignments, and seeding of the default superadmin (`SystemUserSeeder`).
- **Base path**: `/api/v1/system/system-users`
- **Authorization**: `ROLE_ADMIN` or `System User:*` authorities (`READ`, `WRITE`, `EDIT`, `DELETE`).
- **Endpoints**:
  - `POST /` — Create a system user with an assigned role.
  - `GET /` — Paginated list of system users.
  - `GET /{uuid}` — Get a system user by UUID.
  - `PUT /{uuid}` — Update username and assigned role.
  - `PATCH /{uuid}/password` — Change a system user's password.
  - `PATCH /{uuid}/disable` & `PATCH /{uuid}/enable` — Disable or enable a system user account (protects self/admin accounts).
  - `DELETE /{uuid}` — Delete a system user account.

### 5. `user` — Customer User Management
Back-office management of customer `User` accounts.
- **Base path**: `/api/v1/system/users`
- **Authorization**: `ROLE_ADMIN` or `User:*` authorities (`READ`, `WRITE`, `EDIT`).
- **Endpoints**:
  - `POST /` — Create a customer user.
  - `GET /` — Paginated list of customer users.
  - `GET /{uuid}` — Get a customer user by UUID.
  - `PUT /{uuid}` — Update phone code, phone number, name, and date of birth.
  - `PATCH /{uuid}/password` — Change a customer user's password.
  - `PATCH /{uuid}/disable` & `PATCH /{uuid}/enable` — Disable or enable a customer user account.

### 6. `role` — Roles & Permissions (RBAC)
Manages `Role` and `Permission` entities, `SystemPermission` enum definitions, and initial permission seeding (`PermissionSeeder`).
- **Base path**: `/api/v1/system/roles`
- **Authorization**: `ROLE_ADMIN` or `Role:*` / `Permission:READ` authorities.
- **Endpoints**:
  - `POST /` — Create a role.
  - `GET /` — Paginated list of roles.
  - `GET /permissions` — Paginated read-only list of system permissions.
  - `GET /{uuid}` — Get a role by UUID.
  - `PUT /{uuid}` — Update a role's name and description.
  - `DELETE /{uuid}` — Delete a role and its permission associations.
  - `PUT /{uuid}/permissions` — Replace the permissions assigned to a role.
