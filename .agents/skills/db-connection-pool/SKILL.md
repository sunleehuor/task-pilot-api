---
name: db-connection-pool
description: >-
  Guide for configuring and safely using HikariCP database connection pools,
  Open-Session-in-View (OSIV), and Spring @Transactional boundaries across
  modules. Use when adding or modifying datasource pool settings, @Transactional
  methods, Propagation.REQUIRES_NEW, or repository fetch strategies.
---

# DB Connection Pool Skill

Database connections are managed by Spring Boot's default **HikariCP** pool (`spring.datasource.hikari.*`) configured in `src/main/resources/application.properties`, with Open-Session-in-View disabled (`spring.jpa.open-in-view=false`).

## Pool Configuration (`application.properties`)

- `spring.jpa.open-in-view=false`: Prevents holding a Hibernate session / JDBC connection open across controller serialization and HTTP filters.
- `spring.datasource.hikari.maximum-pool-size` (`DB_POOL_MAX_SIZE`, default `10`): Upper bound on concurrent DB connections per app instance. Keep `sum(maximum-pool-size across instances)` comfortably below PostgreSQL `max_connections`.
- `spring.datasource.hikari.minimum-idle` (`DB_POOL_MIN_IDLE`, default `2`): Minimum idle connections maintained for burst readiness without wasting DB memory.
- `spring.datasource.hikari.connection-timeout` (`DB_POOL_CONNECTION_TIMEOUT_MS`, default `5000`): Fail fast (5s) instead of stalling HTTP threads for 30s when the pool is saturated.
- `spring.datasource.hikari.idle-timeout` (`DB_POOL_IDLE_TIMEOUT_MS`, default `300000`): Closes excess idle connections after 5 minutes.
- `spring.datasource.hikari.max-lifetime` (`DB_POOL_MAX_LIFETIME_MS`, default `1740000`): Recycles connections at 29 minutes, safely below network/DB idle limits.
- `spring.datasource.hikari.keepalive-time` (`DB_POOL_KEEPALIVE_TIME_MS`, default `120000`): Validates idle connections every 2 minutes to prevent stale sockets.
- `spring.datasource.hikari.leak-detection-threshold` (`DB_POOL_LEAK_DETECTION_MS`, default `10000`): Logs a warning with stack trace if a connection is checked out for more than 10 seconds.

## Conventions & Rules

1. **Never Nest `REQUIRES_NEW` Inside `@Transactional`**:
   - Calling a `@Transactional(propagation = Propagation.REQUIRES_NEW)` method (such as `AuditLogService.logIndependent(...)`) from inside an active `@Transactional` method suspends the outer transaction (retaining Connection #1) and borrows Connection #2 simultaneously.
   - Under concurrency, this causes HikariCP pool exhaustion and deadlock.
   - Keep `login` / `refresh` flows that invoke `AuditLogService.logIndependent(...)` non-transactional at the outer method level (like `SystemAuthService` and `AuthService`).
   - Inside `@Transactional` write methods, use `AuditLogService.log(...)` (`Propagation.REQUIRED`) so the audit insert shares the same connection.
2. **Keep Slow CPU / External I/O Out of Transactions**:
   - Do not hold a `@Transactional` connection across BCrypt verification (`HashService.verify`) or external HTTP calls when atomicity is not needed.
3. **Avoid Lazy-Loading Failures with `open-in-view=false`**:
   - Map JPA entities to immutable DTO `record`s inside `@Transactional` service methods.
   - For repository methods called outside `@Transactional` (e.g., `JwtAuthenticationFilter`) or accessing associations, declare `@EntityGraph(attributePaths = ...)` on the repository method (avoid `@EntityGraph` on `@ManyToMany` collections with `Pageable` to prevent in-memory pagination).
4. **Never Acquire Raw Connections Without Closing**:
   - Prefer Spring Data JPA repositories or Spring-managed `JdbcTemplate` / MyBatis mappers. If `DataSource.getConnection()` is ever used directly, always wrap it in `try (Connection conn = dataSource.getConnection())`.

## Checklist

1. Verify `spring.jpa.open-in-view=false` remains set in `application.properties`.
2. Ensure no `@Transactional` method calls `Propagation.REQUIRES_NEW` (e.g., `AuditLogService.logIndependent`).
3. Ensure DTO mapping happens before returning from `@Transactional` service methods.
4. Run `.\gradlew.bat spotlessCheck test` after editing.
