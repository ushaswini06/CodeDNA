# Development Roadmap

This roadmap breaks CodeDNA into **small, achievable phases** so you can build, test, and understand every layer step by step—without getting overwhelmed.

> **Golden Rule:** Finish and test one thin vertical slice at a time (Database → Backend API → Frontend UI) before adding the next fancy AI feature.

---

## Phase Overview

```mermaid
flowchart LR
    P0["Phase 0\nSetup & Repos"]
    P1["Phase 1\nAuth & Question Bank"]
    P2["Phase 2\nWorkspace & Judge0"]
    P3["Phase 3\nPython AI Service\n& Hints"]
    P4["Phase 4\nMistake-to-Mastery\nEngine & DNA"]
    P5["Phase 5\nCounterexamples &\nAI Question Gen"]
    P6["Phase 6\nReverse Interviewer\n& Roadmap"]
    P7["Phase 7\nAnalytics, Polish\n& Docker"]

    P0 --> P1 --> P2 --> P3 --> P4 --> P5 --> P6 --> P7
```

---

## Phase-by-Phase Sequence

### Phase 0 — Environment Setup & Skeletons (Foundation)
**Goal:** Confirm all tools run cleanly together before writing real features.
- Initialize Git repository, `.gitignore` (ignore `.env`, `node_modules`, `target`, `__pycache__`), and `.env.example` (variable names only—no secrets!).
- Scaffold three clean folders: `frontend/` (React + Vite + Tailwind), `backend/` (Java 21 + Spring Boot 3), `ai-service/` (Python + FastAPI).
- Add a basic `docker-compose.yml` for **PostgreSQL 16**.
- Verify simple `/health` endpoints work in Spring Boot and FastAPI, and React can call Spring Boot's `/health` with CORS configured.

**Done when:** PostgreSQL runs in Docker, all three apps start locally, and GitHub holds the initial skeleton commit.

---

### Phase 1 — User Authentication & DSA Question Bank (Core MVP)
**Goal:** Users can register, log in, and browse curated coding problems.
- Set up Flyway migration `V1__init_core.sql` (`users`, `topics`, `questions`, `question_topics`, `test_cases`, `code_drafts`).
- Seed 10–15 starter DSA questions across 5 core topics (Arrays, Strings, Hash Maps, Two Pointers, Recursion/DP) with starter code and sample/hidden test cases.
- Implement `auth` module: BCrypt hashing, JWT generation/validation, `/auth/register`, `/auth/login`, `/auth/me`.
- Implement `question` module: list/filter questions, view problem details (hiding hidden test cases!).
- Build React pages: Login, Register, Protected route wrapper, Question List, Question Detail layout.

**Done when:** You can create an account, stay logged in across page refreshes, filter questions by topic/difficulty, and open a problem page.

---

### Phase 2 — Coding Workspace & Judge0 Execution
**Goal:** Users can write code in Monaco Editor, save drafts, run sample tests, and submit solutions safely.
- Add Flyway migration for `submissions` and `submission_results`.
- Integrate Monaco Editor + language selector + auto-saved `code_drafts` in React.
- Build a clean `CodeExecutionClient` interface in Spring Boot backed by **Judge0** using **asynchronous submission tokens** (`wait=false`), storing per-test tokens in `submission_results.judge0_token`.
- Add a lightweight Spring Boot `@Scheduled` poller (with short backoff, execution timeout deadline, and bounded retries for transient `429`/`5xx`/network errors only—never retrying candidate code errors).
- Handle infrastructure failures safely by marking `EXECUTION_UNAVAILABLE` without penalizing DNA or mastery.
- Implement `POST /submissions/run` (sample tests only) and `POST /submissions` (returns `202 Accepted` while running; React polls `GET /submissions/{id}` every `~1.5s`).
- Render test results cleanly in the workspace (Passed / Wrong Answer / TLE / Compile Error / Sandbox Unavailable) plus submission history tab.

**Done when:** Writing a correct solution returns `ACCEPTED` asynchronously, an infinite loop returns `TIME_LIMIT_EXCEEDED` safely, syntax errors show readable compiler feedback, and stopping Judge0 yields a clean `EXECUTION_UNAVAILABLE` message without hanging.

---

### Phase 3 — Separate Python AI Service & AI Hint Generator
**Goal:** Establish secure Spring Boot ↔ Python AI Service ↔ Google Gemini communication.
- Build FastAPI app (`ai-service/`) with `X-Internal-API-Key` middleware and Pydantic schemas.
- Integrate official `google-genai` SDK using `GEMINI_API_KEY` from environment variables.
- Build `aiclient` wrapper in Spring Boot (with timeout + friendly fallback when AI is unavailable).
- Implement `POST /internal/ai/v1/hints` and Spring Boot `hint` module (`ai_hints` table).
- Add progressive Hint Drawer in the Coding Workspace (Level 1 → Level 3).

**Done when:** Requesting a hint sends context through Spring Boot to Python/Gemini, stores it in PostgreSQL, and never spoils the full solution on Level 1.

---

### Phase 4 — Signature Feature: Adaptive Mistake-to-Mastery Engine & Problem-Solving DNA
**Goal:** Turn raw failed submissions into evidence-based learning insights.
- Add Flyway migration for `mistake_types` (seeded!), `mistake_events`, `mistake_patterns` (with `UNIQUE NULLS NOT DISTINCT (user_id, mistake_type_id, topic_id)`), `topic_mastery`, and `dna_snapshots`.
- Implement `POST /internal/ai/v1/analyze-mistake` returning validated canonical `mistakeCode` items.
- Build Spring Boot `mistake`, `dna`, and `engine` modules:
  - Analyze failed attempts asynchronously (so Judge0 verdict returns cleanly with no message broker needed).
  - Recompute `occurrence_count` and `distinct_questions_count` via `COUNT(DISTINCT question_id)` from `mistake_events` (using `IS NOT DISTINCT FROM` for nullable `topic_id`).
  - Implement multi-attempt state transitions: `OBSERVED` → `EMERGING` → `CONFIRMED_PATTERN` → `IMPROVING` → `MASTERED`.
  - Validate mastery using **relevant, distinct clean attempts** only (ignore unrelated topics, dry-runs, repeated same-question solves, and infrastructure failures).
  - Compute transparent `topic_mastery` scores with `confidence_level` badges and record daily `dna_snapshots`.
- Build React **Problem-Solving DNA** dashboard clearly distinguishing *observed slips* vs. *confirmed recurring patterns*.

**Done when:** One wrong submission (or 3 retries on the *same* question) does **not** trigger `CONFIRMED_PATTERN`; repeating the same bug across multiple distinct questions promotes it, and solving unrelated topics does **not** mark it `MASTERED`—only 3+ distinct relevant clean attempts do.

---

### Phase 5 — Counterexample Challenges & AI Question Generator
**Goal:** Actively challenge weak mental models with personalized debugging and practice.
- Add `counterexample_challenges` table and backend module.
- Implement `generate-counterexample` in Python AI service.
- Add **Judge0 verification** in Spring Boot so generated counterexamples are tested against real execution instead of blindly trusting AI output.
- Build interactive Counterexample Challenge UI (student predicts buggy output vs. expected output, then sees explanation).
- Implement `AI Question Generator` saving private `AI_GENERATED` questions tied to weak topics/mistake patterns.

**Done when:** After triggering a recurring mistake, a student can solve a real verified failing input challenge and generate a targeted practice question.

---

### Phase 6 — Reverse AI Interviewer & Adaptive Learning Roadmap
**Goal:** Simulate real interviews and turn insights into a clear weekly plan.
- Add `interview_sessions`, `interview_messages`, `learning_roadmaps`, and `roadmap_items` tables.
- Implement multi-turn Reverse AI Interviewer endpoints + final scoring rubric.
- Build clean chat-style Interview Mode UI alongside the problem workspace.
- Implement Adaptive Learning Roadmap generator linking every recommended question to a topic and (when relevant) a confirmed `mistake_pattern`.

**Done when:** You can finish a mock reverse interview with a structured rubric score and check off items on your personalized roadmap.

---

### Phase 7 — Performance Analytics, Hardening & Docker Polish
**Goal:** Make CodeDNA portfolio-ready, reliable, and easy for anyone to run.
- Build Analytics dashboard charts (streaks, topic accuracy, mistake frequency trend, DNA history from `dna_snapshots`).
- Add rate limiting on `/submissions` and AI endpoints, plus thorough validation tests.
- Write unit tests for core engine logic (duplicate global `NULL` pattern prevention, `distinct_questions_count` ignoring same-question retries, unrelated topics not granting mastery credit, state transitions `OBSERVED` → `CONFIRMED_PATTERN` → `MASTERED`, and Judge0 retry vs. no-retry rules!).
- Package `frontend`, `backend`, `ai-service`, and `postgres` in `docker-compose.yml` with clear setup instructions.
- Review security checklist (CORS, hidden tests never leaked, no secrets committed, non-root Docker users).

**Done when:** A fresh user can clone the repo, configure `.env`, run Docker Compose, and experience the entire Mistake-to-Mastery loop smoothly.

---

## Student Git & GitHub Workflow

Keep your Git history clean and stress-free:
1. Keep `main` always working.
2. Create one short-lived branch per feature: e.g., `feature/auth-jwt`, `feature/judge0-runner`, `feature/mistake-engine`.
3. Write clear commit messages describing *what* changed (e.g., `Add Flyway V1 schema for users and questions`).
4. Double-check `git status` and `git diff` before committing so `.env` or API keys are **never** pushed!

---

## Beginner Tips to Stay Unstuck

- **Test endpoints early** with Postman or FastAPI's built-in `/docs` page before debugging React.
- **Stub AI responses first** when building the Mistake-to-Mastery Engine state machine so you can verify your Java math without waiting on Gemini API calls.
- **Log request IDs and clear error messages**—never silently swallow exceptions with empty `catch` blocks.
- **Keep scope realistic:** 15 high-quality curated DSA problems with rock-solid test cases beat 500 unverified ones.

