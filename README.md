# CodeDNA — AI-Powered Adaptive Coding Interview Platform

CodeDNA is a full-stack coding interview preparation platform designed to analyze **how** you solve programming problems—not just whether your final code passes test cases.

Instead of giving you random LeetCode-style problems, CodeDNA tracks your coding attempts over time, detects recurring mistake patterns, builds an evidence-based **Problem-Solving DNA** profile, challenges you with targeted counterexamples, and simulates technical interviews using Google Gemini.

> **Project Status:** Stage 1 — Architecture & Documentation Complete (awaiting review and approval before writing application code).

---

## Key Idea: Adaptive Mistake-to-Mastery Engine

Most coding platforms tell you **"Wrong Answer"** and move on. CodeDNA closes the learning loop across **multiple attempts**:

```text
Attempt & Evaluate → Detect Mistakes → Gather Multi-Attempt Evidence → Build Problem-Solving DNA
        ↑                                                                          ↓
Track Improvement Over Time ← Personalized Roadmap & Practice ← Counterexample Challenge
```

**Core Principle:** CodeDNA never judges your ability from a single submission. One bug could just be a typo. A weakness is only confirmed when evidence appears across multiple attempts and questions—and your status moves toward `IMPROVING` and `MASTERED` as you stop repeating that mistake.

---

## Application Modules

1. **User Authentication** — Registration, login, JWT-based sessions, and user profile preferences.
2. **DSA Question Bank** — Curated coding problems filtered by topic, difficulty, and status.
3. **Coding Workspace** — In-browser code editor (Monaco Editor), language selector, starter code, and auto-saved drafts.
4. **Code Submission and Evaluation** — Runs untrusted code safely inside Judge0 (isolated sandbox) and evaluates test cases.
5. **AI Question Generator** — Creates personalized DSA practice problems targeting your weak concepts.
6. **AI Hint Generator** — Provides progressive, step-by-step hints without spoiling the full solution.
7. **AI Mistake Detective** — Analyzes failed attempts to classify coding and conceptual mistakes.
8. **Problem-Solving DNA** — Builds an evolving, evidence-based profile of your strengths, recurring bugs, and coding habits.
9. **Counterexample Challenge Generator** — Generates minimal test inputs that break *your* specific buggy code so you learn to spot edge cases.
10. **Reverse AI Interviewer** — Simulates interactive technical interviews where the AI probes your reasoning, edge cases, and trade-offs.
11. **Adaptive Learning Roadmap** — Generates a prioritized study plan linked directly to your confirmed weaknesses.
12. **Performance Analytics** — Visualizes pass rates, streaks, topic accuracy, and improvement trends over time.

---

## High-Level Architecture

CodeDNA uses a simple, maintainable **4-part architecture**:

1. **Frontend (`codedna-frontend`)** — React (JavaScript) + Tailwind CSS + Monaco Editor. Communicates only with the Spring Boot backend via REST APIs.
2. **Backend (`codedna-backend`)** — Java 21 + Spring Boot **modular monolith**. Owns authentication, business logic, database access, Judge0 orchestration, and the Adaptive Mistake-to-Mastery Engine.
3. **AI Service (`codedna-ai-service`)** — Separate, stateless Python (FastAPI) service powered by Google Gemini API. Called **only** by Spring Boot over an internal API.
4. **Infrastructure** — PostgreSQL (persistent data) and Judge0 CE (isolated code execution sandbox).

```text
[React Frontend] ──REST/JSON──► [Spring Boot Backend] ──SQL──► [PostgreSQL]
                                      │        │
                              REST    │        │ Internal REST
                                      ▼        ▼
                                  [Judge0]  [Python AI Service] ──► [Google Gemini API]
```

---

## Planned Repository Structure

Once approved, the codebase will be organized as a clean monorepo:

```text
CodeDNA/
├── README.md
├── docs/                          # Architecture, database, API, tech stack, roadmap
│   ├── system-architecture.md
│   ├── database-design.md
│   ├── api-design.md
│   ├── technology-stack.md
│   └── development-roadmap.md
├── frontend/                      # React + Tailwind CSS + Monaco Editor (future phase)
├── backend/                       # Java 21 + Spring Boot modular monolith (future phase)
├── ai-service/                    # Python FastAPI + Google Gemini API (future phase)
├── docker-compose.yml             # Local setup for PostgreSQL, Judge0, services (future phase)
└── .env.example                   # Template showing required environment variable names (no secrets)
```

---

## Documentation Index

Start reading in this order:

1. [System Architecture](docs/system-architecture.md) — Components, communication flows, signature engine design, and security model.
2. [Technology Stack](docs/technology-stack.md) — Why each technology was chosen, beginner-friendly explanations, and trade-offs.
3. [Database Design](docs/database-design.md) — PostgreSQL entities, relationships, ER diagram, and multi-attempt evidence schema.
4. [API Design](docs/api-design.md) — External REST API (React ↔ Spring Boot) and internal AI service API contracts.
5. [Development Roadmap](docs/development-roadmap.md) — Step-by-step build sequence, milestones, Git workflow, and learning tips.

---

## Security Highlights (No Secrets in Code)

- **Never commit API keys or passwords** to Git. All secrets (`GEMINI_API_KEY`, `DB_PASSWORD`, `JWT_SECRET`, `AI_SERVICE_API_KEY`, `JUDGE0_API_KEY`) are loaded strictly from environment variables.
- **Browser never talks directly** to Gemini, Judge0, or PostgreSQL.
- **Untrusted code runs strictly in Judge0's isolated sandbox** with CPU, memory, and network limits.
- **Passwords are hashed with BCrypt**, routes are protected by **Spring Security + JWT**, and AI/execution endpoints will be rate-limited.

---

## Current Next Step

Please review the five documents in `docs/`. Once you approve the architecture (or share any adjustments you'd like), we will move into **Phase 0 & Phase 1** of the [Development Roadmap](docs/development-roadmap.md).

