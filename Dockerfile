# syntax=docker/dockerfile:1

# ========================================
# Stage 1: Build
# ========================================
FROM eclipse-temurin:25-jdk AS builder

WORKDIR /workspace

# Copy Gradle wrapper and build metadata first for better layer caching
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle

RUN chmod +x gradlew \
    && ./gradlew dependencies --no-daemon

# Copy application source and build the executable Boot JAR
COPY src ./src

RUN ./gradlew bootJar -x test --no-daemon \
    && cp "$(find build/libs -maxdepth 1 -name '*.jar' ! -name '*-plain.jar' | head -n 1)" /workspace/app.jar

# ========================================
# Stage 2: Runtime
# ========================================
FROM eclipse-temurin:25-jre

WORKDIR /app

# Create non-root user and writable logs directory (for Tomcat access logs)
RUN groupadd --system appgroup \
    && useradd --system --gid appgroup --create-home appuser \
    && mkdir -p /app/logs \
    && chown -R appuser:appgroup /app

COPY --from=builder --chown=appuser:appgroup /workspace/app.jar /app/app.jar

USER appuser

# Default JVM options (override at runtime via -e JAVA_OPTS="...")
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"

EXPOSE 8080

# Supports runtime env vars (`docker run --env-file .env`) and mounted `.env`
# (`-v $(pwd)/.env:/app/.env:ro`) via `spring.config.import=optional:file:.env[.properties]`
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
