# ==========================================================
# CodeDNA Spring Boot Backend — Production Multi-Stage Dockerfile
# Optimized for Render (Java 21 + 512 MB RAM-safe JVM flags)
# Never embeds secrets or .env files.
# ==========================================================

FROM maven:3.9.11-eclipse-temurin-21-alpine AS builder
WORKDIR /build

COPY pom.xml ./
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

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

