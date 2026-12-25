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
RUN delay=15; \
    for attempt in 1 2 3 4 5; do \
      if mvn clean package -DskipTests -B -U \
          -Dmaven.artifact.threads=2 \
          -Daether.connector.http.retryHandler.count=5; then \
        exit 0; \
      fi; \
      if [ "$attempt" -eq 5 ]; then \
        echo "Maven build failed after 5 attempts." >&2; \
        exit 1; \
      fi; \
      echo "Maven build attempt $attempt failed; clearing cached .lastUpdated markers and retrying in ${delay}s..."; \
      find /root/.m2/repository -name '*.lastUpdated' -delete 2>/dev/null || true; \
      sleep "$delay"; \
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

