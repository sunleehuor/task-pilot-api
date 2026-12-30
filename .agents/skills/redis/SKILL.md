---
name: redis
description: >-
  Guide for configuring and using Redis with Lettuce connection pooling and
  RedisTemplate serialization in this Spring Boot project. Use when modifying
  Redis connection/pool settings, adding Redis-backed caching, rate limiting, or
  token/session storage across modules.
---

# Redis Skill

Redis integration uses `spring-boot-starter-data-redis` with **Lettuce** and **Apache Commons Pool 2** (`org.apache.commons:commons-pool2` in `build.gradle`), configured via `RedisConfig` under `com.company.taskpilot.configurations` and `spring.data.redis.*` properties in `src/main/resources/application.properties`.

## Configuration (`application.properties` & `.env.example`)

- `spring.data.redis.host` (`REDIS_HOST`, default `localhost`)
- `spring.data.redis.port` (`REDIS_PORT`, default `6379`)
- `spring.data.redis.password` (`REDIS_PASSWORD`, default empty)
- `spring.data.redis.database` (`REDIS_DATABASE`, default `0`)
- `spring.data.redis.timeout` (`REDIS_TIMEOUT`, default `60000ms`)
- Lettuce pool (`commons-pool2` required on classpath):
  - `spring.data.redis.lettuce.pool.max-active` (`REDIS_POOL_MAX_ACTIVE`, default `8`)
  - `spring.data.redis.lettuce.pool.max-idle` (`REDIS_POOL_MAX_IDLE`, default `8`)
  - `spring.data.redis.lettuce.pool.min-idle` (`REDIS_POOL_MIN_IDLE`, default `2`)
  - `spring.data.redis.lettuce.pool.max-wait` (`REDIS_POOL_MAX_WAIT`, default `-1ms`)

## Serialization (`RedisConfig.java`)

- `RedisTemplate<String, Object>` uses:
  - `RedisSerializer.string()` for keys and hash keys.
  - `RedisSerializer.json()` for values and hash values.
- Do not switch back to `JdkSerializationRedisSerializer` or deprecated Jackson 2 serializers (`GenericJackson2JsonRedisSerializer`).
- For plain string values/counters, Spring Boot's auto-configured `StringRedisTemplate` may also be injected.

## Conventions & Rules

1. **Constructor Injection**: Inject `RedisTemplate<String, Object>` or `StringRedisTemplate` via Lombok `@RequiredArgsConstructor` with `private final` fields.
2. **Key Naming & TTLs**:
   - Use colon-delimited, module-scoped key prefixes (e.g., `auth:refresh:<id>`, `ratelimit:<scope>:<key>`).
   - Always specify a TTL (`Duration`) for ephemeral, cache, or token entries so keys do not grow unbounded.
3. **Keep Redis I/O Out of DB Transactions**:
   - Avoid holding PostgreSQL `@Transactional` connections open while performing Redis network calls unless strictly required.
4. **Security**:
   - Never read `.env` directly or hardcode `REDIS_PASSWORD` in `application.properties` or Java code; always use `${REDIS_PASSWORD:}`.

## Checklist

1. Keep `spring.data.redis.*` and `spring.data.redis.lettuce.pool.*` properties aligned between `application.properties` and `.env.example`.
2. Ensure `RedisTemplate<String, Object>` uses `RedisSerializer.string()` and `RedisSerializer.json()`.
3. Run `.\gradlew.bat spotlessCheck test` after Java edits.
