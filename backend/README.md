# CodeDNA Backend

Planned stack: **Java 21 + Spring Boot 3.x + Spring Security (JWT) + Spring Data JPA + Flyway + PostgreSQL 16**.

Structured as a **modular monolith**: each feature package lives under `src/main/java/com/codedna/backend/`.

## Planned Modules
`auth`, `question`, `workspace`, `submission`, `aiclient`, `hint`, `mistake`, `generator`, `counterexample`, `interviewer`, `dna`, `roadmap`, `analytics`, `engine`

## Database Migrations
Versioned Flyway SQL migrations will live in `src/main/resources/db/migration/` (e.g., `V1__init_core.sql`).

