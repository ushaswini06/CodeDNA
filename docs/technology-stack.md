# Technology Stack

This document explains **why** each technology was chosen for CodeDNA, what alternatives were considered, and how each piece fits into your learning journey as a developer.

---

## 1. Summary Table

| Layer | Selected Technology | Primary Role |
| :--- | :--- | :--- |
| **Frontend UI** | React (JavaScript) + Vite | Single-page web app with fast local development and reusable components. |
| **Styling** | Tailwind CSS | Utility-first CSS for rapid, clean, responsive UI without large custom stylesheets. |
| **Code Editor** | Monaco Editor (`@monaco-editor/react`) | VS Code–style editing experience with syntax highlighting and code formatting. |
| **Backend Core** | Java 21 + Spring Boot 3.x | Structured, strongly typed modular monolith hosting all core business logic and REST APIs. |
| **Security** | Spring Security + JWT + BCrypt | Route protection, role-based access control, and secure password hashing. |
| **Data Access** | Spring Data JPA (Hibernate) | Maps Java entities to PostgreSQL tables and prevents SQL injection via parameterized queries. |
| **Database** | PostgreSQL 16 | Reliable relational database supporting structured relationships, constraints, and `JSONB`. |
| **AI Service** | Python 3.11+ + FastAPI + Pydantic | Separate lightweight service wrapping the Gemini API with strict schema validation. |
| **AI Model** | Google Gemini API (`google-genai` SDK) | Powers hints, mistake detective, question generation, counterexamples, and interviews. |
| **Code Sandbox** | Judge0 CE (API or Docker) | Safely compiles and runs untrusted candidate code inside isolated containers. |
| **Version Control** | Git & GitHub | Branching, pull requests, commit history, and portfolio visibility. |
| **Containerization** | Docker & Docker Compose | Consistent local environment across PostgreSQL, services, and optional Judge0. |

---

## 2. Detailed Justifications (Beginner-Friendly)

### 2.1 Frontend: React + JavaScript + Tailwind CSS + Monaco Editor
- **React (JavaScript):**
  - The most widely used frontend library with tons of beginner-friendly tutorials and community support.
  - Component-based design maps naturally to CodeDNA's workspace panels (problem description, editor, test output, AI hint drawer, DNA charts).
  - Starting with **JavaScript** (instead of adding TypeScript immediately) keeps the initial learning curve focused on React, API integration, and core platform logic. *(You can migrate to TypeScript later as an optional polish step.)*
- **Vite (Build Tool):**
  - Starts the dev server almost instantly and refreshes changes smoothly compared to older tools like Create React App (which is deprecated).
- **Tailwind CSS:**
  - Lets you build clean, modern interview-platform UIs right inside your JSX without juggling dozens of CSS files and class naming conflicts.
- **Monaco Editor:**
  - It is literally the editor engine powering **VS Code**. Candidates immediately feel comfortable with syntax highlighting, auto-indent, bracket matching, and multi-language support.

### 2.2 Backend: Java 21 + Spring Boot + Spring Security + Spring Data JPA
- **Java 21:**
  - Long-Term Support (LTS) release with clean modern syntax (records for DTOs, pattern matching, cleaner switch expressions) and strong compile-time error catching.
- **Spring Boot 3.x:**
  - Industry-standard backend framework with built-in dependency injection, REST controllers, validation, testing, and clear modular project structure.
  - Great career value for backend/full-stack software engineering interviews.
- **Spring Security + BCrypt + JWT:**
  - Instead of writing insecure custom login checks, Spring Security provides battle-tested authentication filters and role-based access control.
  - **JWT (JSON Web Token)** works cleanly with a React SPA + REST API architecture (stateless and easy to understand).
- **Spring Data JPA:**
  - Saves you from writing repetitive boilerplate SQL for basic CRUD operations while keeping full relational power (and letting you write custom JPQL/native SQL for analytics queries when needed).
- **Flyway (Recommended addition during Phase 1):**
  - Tracks database schema changes as versioned SQL files (e.g., `V1__init.sql`), so everyone running the project gets the exact same tables automatically instead of relying on Hibernate auto-generating unpredictable schema edits.

### 2.3 AI Service: Python + FastAPI + Pydantic + Google Gemini API
- **Why Python instead of calling Gemini straight from Java?**
  - Google's AI tooling, prompt experimentation workflows, and community examples are overwhelmingly Python-first.
  - Keeping AI logic in a separate service teaches you **real-world inter-service communication** (Java ↔ Python over REST) without forcing full microservices complexity.
- **Why FastAPI over Flask/Django?**
  - **FastAPI** automatically validates incoming and outgoing JSON using **Pydantic** models, generates interactive Swagger documentation (`/docs`) out of the box, and handles async HTTP calls cleanly.
  - Much lighter than Django (we don't need Django's ORM or admin panel since Spring Boot owns PostgreSQL).
- **Why Google Gemini API?**
  - Strong code-reasoning capabilities, native **structured JSON output** support, generous free/developer tier for student projects, and a clean official Python SDK (`google-genai`).

### 2.4 Database: PostgreSQL
- **Why PostgreSQL instead of MongoDB?**
  - CodeDNA's core data is strongly relational: *a user has many submissions; a submission belongs to a question and produces many test results and mistake events; patterns link users, mistake types, and topics.*
  - Relational foreign keys, constraints, and `GROUP BY` aggregations make our **Adaptive Mistake-to-Mastery Engine** and **Performance Analytics** accurate and reliable.
  - **Bonus:** PostgreSQL's `JSONB` column type lets us store flexible structured data (like starter code maps, question examples, or interview message evaluations) right alongside strict relational tables—giving us the best of both worlds!

### 2.5 Code Execution: Judge0 API / Isolated Sandbox
- **Why not run user code with Java `ProcessBuilder` or Python `exec()`?**
  - Executing arbitrary code submitted over the internet directly on your own backend server is a **critical security vulnerability** (a user could run an infinite loop, crash your server, or read environment variables like `GEMINI_API_KEY`).
- **Why Judge0?**
  - Open-source, widely adopted code execution system supporting Java, Python, C++, JavaScript, and more.
  - Provides resource limits (CPU time, memory) and sandbox isolation out of the box.
  - Clean REST API with a simple `submit → poll/result` workflow.
- **Pragmatic student strategy:**
  - During local development, a hosted Judge0 endpoint (or small Docker Compose setup) avoids heavy hardware requirements. Because Spring Boot hides Judge0 behind a `CodeExecutionClient` interface, you can switch between hosted and self-hosted Judge0 later by changing **only environment variables**.

### 2.6 Development Tools: Git, GitHub, Docker
- **Git & GitHub:** Track every feature in focused branches, practice clean commit messages, and showcase your architecture docs + incremental progress publicly.
- **Docker & Docker Compose:** Eliminates the *"it works on my machine"* problem—anyone cloning the repo can spin up PostgreSQL (and later all services) with one command.

---

## 3. Alternatives Considered & Why We Skipped Them (For Now)

| Alternative | Why We Skipped It in V1 |
| :--- | :--- |
| **Microservices (separate service per module)** | Too much infrastructure overhead for a student project; modular monolith gives cleaner learning and faster progress. |
| **Kafka / RabbitMQ message queues** | Helpful at massive scale, unnecessary right now. Simple `@Async` tasks in Spring Boot handle background AI analysis cleanly in V1. |
| **Redis caching** | Adds another moving part before we have performance bottlenecks. PostgreSQL handles our early load comfortably. |
| **Custom Docker-in-Docker code runner** | Harder to secure correctly than Judge0. Reusing Judge0 saves weeks of tricky Linux security engineering. |
| **Vector Database (e.g., Pinecone/Chroma)** | Not required for V1 because our question metadata, topics, and mistake tags are structured in PostgreSQL. Can be revisited later if semantic question search is needed. |

---

## 4. Environment Variables Reference (No Secrets Stored)

When we start implementing, each service will read configuration from environment variables (never hardcoded):

| Variable Name | Used By | Purpose |
| :--- | :--- | :--- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Spring Boot | PostgreSQL connection settings. |
| `JWT_SECRET`, `JWT_EXPIRATION_MS` | Spring Boot | Signing key and lifetime for authentication tokens. |
| `AI_SERVICE_URL` | Spring Boot | Internal base URL for `codedna-ai-service` (e.g., `http://localhost:8000`). |
| `AI_SERVICE_API_KEY` | Spring Boot & Python AI Service | Shared secret validating that only Spring Boot calls the AI service. |
| `GEMINI_API_KEY` | Python AI Service | Secret key for calling Google Gemini API. |
| `GEMINI_MODEL` | Python AI Service | Configurable Gemini model name so you can upgrade without code edits. |
| `JUDGE0_BASE_URL`, `JUDGE0_API_KEY` | Spring Boot | Endpoint (and optional key if hosted) for Judge0 execution sandbox. |
| `CORS_ALLOWED_ORIGINS` | Spring Boot | Allowed frontend origin(s), e.g., `http://localhost:5173`. |
| `VITE_API_BASE_URL` | React Frontend | Backend API base URL (e.g., `http://localhost:8080/api/v1`). |

