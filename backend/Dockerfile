# ==========================================================
# CodeDNA Spring Boot Backend — Production Multi-Stage Dockerfile
# Optimized for Render (Java 21 + 512 MB RAM-safe JVM flags)
# Never embeds secrets or .env files.
# ==========================================================

FROM maven:3.9.11-eclipse-temurin-21-alpine AS builder
WORKDIR /build

COPY pom.xml ./
COPY src ./src

# Throttle concurrent Maven Central downloads and retry transient HTTP 429s with exponential backoff
RUN set -eu; \
    attempt=1; \
    max_attempts=4; \
    delay=15; \
    while :; do \
      if mvn clean package -DskipTests -B \
          -Dmaven.artifact.threads=2 \
          -Daether.connector.http.retryHandler.count=5; then \
        break; \
      fi; \
      if [ "$attempt" -ge "$max_attempts" ]; then \
        echo "Maven build failed after $max_attempts attempts." >&2; \
        exit 1; \
      fi; \
      echo "Maven build attempt $attempt failed (possible HTTP 429); retrying in ${delay}s..."; \
      sleep "$delay"; \
      attempt=$((attempt + 1)); \
      delay=$((delay * 2)); \
    done

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S codedna && adduser -S codedna -G codedna

COPY --from=builder /build/target/codedna-backend-0.0.1-SNAPSHOT.jar /app/app.jar
RUN chown -R codedna:codedna /app

USER codedna

EXPOSE 8081

# Keep total JVM RSS safely under Render's 512 MB free-tier memory limit
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65.0 -XX:+UseSerialGC -Xss512k -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["java", "-jar", "/app/app.jar"]

