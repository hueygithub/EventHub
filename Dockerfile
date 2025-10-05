## Multi-stage Dockerfile for EventHub (ARM + AMD64 friendly)
## Stage 1: Build using Maven + Temurin (includes JDK)
FROM maven:3.9.9-eclipse-temurin-17 AS builder
WORKDIR /build

# Pre-copy only files that affect dependency resolution to leverage caching
COPY pom.xml .
COPY .mvn/ .mvn
COPY mvnw .
RUN chmod +x mvnw \
    && sed -i 's/\r$//' mvnw || true

# Go offline (best-effort, won't fail build if some plugins skip)
RUN ./mvnw -q dependency:go-offline || true

# Copy source
COPY src src

# Build (skip tests for container image build speed)
RUN ./mvnw -q clean package -DskipTests \
    && cp target/*.jar app.jar

## Stage 2: Slim runtime (JRE only)
FROM eclipse-temurin:17-jre-jammy AS runner
WORKDIR /app

# Non-root user (optional; comment out if filesystem writes are needed elsewhere)
RUN useradd -u 10001 -r -s /sbin/nologin appuser && chown appuser /app
USER appuser

EXPOSE 8080

# Copy built fat jar
COPY --from=builder /build/app.jar ./app.jar

# Health hints (optional; Docker Compose can still use /actuator/health if enabled)
HEALTHCHECK --interval=30s --timeout=3s --retries=3 CMD ["/bin/sh", "-c", "exec 3<>/dev/tcp/127.0.0.1/8080 || exit 1"]

ENTRYPOINT ["java","-jar","app.jar"]

# Usage:
# docker build -t eventhub-webapp .
# docker run -p 8080:8080 eventhub-webapp
