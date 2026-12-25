# API Design

This document defines the REST API contracts for CodeDNA:
1. **External API (`/api/v1`)** — React Frontend ↔ Spring Boot Backend.
2. **Internal AI Service API (`/internal/ai/v1`)** — Spring Boot Backend ↔ Python FastAPI AI Service.

> **Security rule:** The browser **only** calls `/api/v1`. The `/internal/ai/v1` endpoints are never exposed publicly and require an internal service key header (`X-Internal-API-Key`).

---

## 1. Conventions & Standards

### Authentication
- All protected `/api/v1` endpoints expect:
  ```http
  Authorization: Bearer <jwt_access_token>
  ```
- Public endpoints: `POST /api/v1/auth/register`, `POST /api/v1/auth/login`, and `GET /api/v1/health`.

### Standard Error Response
Every error returns consistent JSON so the React frontend can display clear messages:

```json
{
  "timestamp": "2026-12-25T10:15:30Z",
  "status": 400,
  "error": "BAD_REQUEST",
  "message": "Validation failed for one or more fields.",
  "path": "/api/v1/submissions",
  "details": {
    "sourceCode": "Source code must not be blank"
  }
}
```

### Common HTTP Status Codes
| Code | Meaning |
| :--- | :--- |
| `200 OK` | Request succeeded. |
| `201 Created` | Resource created (user, submission, session, generated question). |
| `202 Accepted` | Request accepted; processing asynchronously (e.g., Judge0 / AI job). |
| `400 Bad Request` | Invalid input or validation error. |
| `401 Unauthorized` | Missing, invalid, or expired JWT. |
| `403 Forbidden` | Valid JWT, but user lacks permission (e.g., accessing another user's submission or admin route). |
| `404 Not Found` | Resource does not exist. |
| `409 Conflict` | Duplicate email/username or conflicting state. |
| `429 Too Many Requests` | Rate limit hit on AI or code execution endpoints. |
| `502 / 503` | Upstream dependency (Judge0 or AI service) temporarily unavailable. |

### Pagination Format
List endpoints accept `?page=0&size=20&sort=createdAt,desc` and return:
```json
{
  "content": [ ],
  "page": 0,
  "size": 20,
  "totalElements": 124,
  "totalPages": 7
}
```

---

## 2. External API (`/api/v1`) — React ↔ Spring Boot

### 2.1 Authentication (`auth`)

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/register` | Public | Create account (`username`, `email`, `password`, `fullName`). |
| `POST` | `/api/v1/auth/login` | Public | Authenticate with email + password; returns JWT and user summary. |
| `POST` | `/api/v1/auth/logout` | User | Instructs client to clear token (and invalidates server session if added later). |
| `GET` | `/api/v1/auth/me` | User | Returns current user's profile and preferences. |
| `PATCH` | `/api/v1/auth/me` | User | Updates `fullName`, `targetLevel`, or `preferredLanguage`. |

### 2.2 DSA Question Bank (`question`)

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/topics` | User | Lists all DSA topics with question counts. |
| `GET` | `/api/v1/questions` | User | Paginated list. Filters: `difficulty`, `topicSlug`, `status` (`SOLVED`/`ATTEMPTED`/`UNSOLVED`), `source`, `search`. |
| `GET` | `/api/v1/questions/{slug}` | User | Full problem statement, constraints, examples, starter code, and **sample test cases only** (never hidden tests!). |
| `POST` | `/api/v1/questions` | Admin | Create a new curated question and test cases. |
| `PUT` | `/api/v1/questions/{id}` | Admin | Update question details or test cases. |

### 2.3 Coding Workspace (`workspace`)

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/workspace/drafts/{questionId}?language=java` | User | Loads saved draft (or falls back to starter code). |
| `PUT` | `/api/v1/workspace/drafts/{questionId}` | User | Auto-saves `{ language, code }`. |

### 2.4 Code Submission & Evaluation (`submission`)

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/submissions/run` | User | Dry-run code against **sample test cases** (or custom input) without recording a formal attempt or affecting DNA/mastery. |
| `POST` | `/api/v1/submissions` | User | Formally submit code; queues all tests asynchronously in Judge0 (`wait=false`), saves tokens, and returns `202 Accepted` (`PENDING`/`RUNNING`). |
| `GET` | `/api/v1/submissions/{submissionId}` | User (Owner) | Polled by React (~every `1.5s`) while `PENDING`/`RUNNING`. Returns final verdict (`ACCEPTED`, `WRONG_ANSWER`, `TIME_LIMIT_EXCEEDED`, `EXECUTION_UNAVAILABLE`, etc.), pass counts, runtime, memory, sample outputs, and mistake analysis status. |
| `GET` | `/api/v1/questions/{questionId}/submissions` | User | Lists the current user's past attempts for one question. |

**Example Request — `POST /api/v1/submissions`:**
```json
{
  "questionId": "2f6c1a2e-7b5d-4b88-9f1a-1234567890ab",
  "language": "java",
  "sourceCode": "class Solution { ... }",
  "approachNotes": "Using two pointers from both ends to keep space O(1)."
}
```

**Example Initial Response (`202 Accepted` while Judge0 runs asynchronously):**
```json
{
  "id": "8a1c3f4e-9d2a-4c11-8e2b-abcdef012345",
  "status": "RUNNING",
  "passedTests": 0,
  "totalTests": 10,
  "pollAfterMs": 1500,
  "mistakeAnalysisStatus": "NOT_STARTED",
  "submittedAt": "2026-12-25T10:20:00Z"
}
```

**Example Final Response from `GET /api/v1/submissions/{id}` (`200 OK`):**
```json
{
  "id": "8a1c3f4e-9d2a-4c11-8e2b-abcdef012345",
  "status": "WRONG_ANSWER",
  "passedTests": 7,
  "totalTests": 10,
  "runtimeMs": 42,
  "memoryKb": 18432,
  "mistakeAnalysisStatus": "PROCESSING",
  "sampleResults": [
    { "testOrder": 1, "status": "PASSED", "actualOutput": "true" }
  ],
  "submittedAt": "2026-12-25T10:20:00Z",
  "completedAt": "2026-12-25T10:20:04Z"
}
```

> **If Judge0 fails or times out:** `status` becomes `EXECUTION_UNAVAILABLE` with a friendly message (`"Code execution service timed out—please retry. This attempt will not affect your mastery or DNA."`). No `mistake_events` are created for infrastructure failures.

### 2.5 AI Hint Generator (`hint`)

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/ai/hints` | User | Requests a progressive hint (`questionId`, `submissionId?`, `currentCode`, `hintLevel`: `1`–`3`). |
| `GET` | `/api/v1/ai/hints?questionId={id}` | User | Returns previously unlocked hints for that question so the user doesn't pay/repeat. |

### 2.6 AI Question Generator (`generator`)

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/ai/questions/generate` | User | Generates a personalized practice problem targeting selected `topicSlug`, `difficulty`, and optional `mistakePatternId`. Saves as private `AI_GENERATED` question. |

### 2.7 AI Mistake Detective (`mistake`)

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/mistakes/submissions/{submissionId}` | User (Owner) | Gets mistake events detected for a specific submission. |
| `GET` | `/api/v1/mistakes` | User | Paginated history of individual `mistake_events` (filters: `topicSlug`, `mistakeCode`). |
| `GET` | `/api/v1/mistakes/patterns` | User | Returns aggregated `mistake_patterns` showing `occurrenceCount`, `distinctQuestionsCount` (exact `COUNT(DISTINCT question_id)`), `consecutiveCleanAttempts` (distinct **relevant** accepted questions after `last_seen_at`), `confidenceLevel`, and `status` (`OBSERVED` → `MASTERED`). |

### 2.8 Problem-Solving DNA (`dna`)

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/dna/profile` | User | Current evidence-based Problem-Solving DNA: strengths, confirmed recurring patterns, emerging habits, topic mastery summary, and overall confidence notice. |
| `GET` | `/api/v1/dna/history?range=30d` | User | Returns `dna_snapshots` over time (`30d`, `90d`, `all`) for progress charts. |

**Example Response — `GET /api/v1/dna/profile`:**
```json
{
  "overallScore": 68.5,
  "totalAttemptsAnalyzed": 24,
  "evidenceNotice": "Scores are based on 24 attempts across 11 questions.",
  "dimensions": {
    "edgeCaseAwareness": { "score": 52, "confidence": "HIGH" },
    "timeComplexity": { "score": 74, "confidence": "MEDIUM" },
    "debuggingConsistency": { "score": 79, "confidence": "HIGH" },
    "hintIndependence": { "score": 69, "confidence": "HIGH" }
  },
  "confirmedPatterns": [
    {
      "mistakeCode": "OFF_BY_ONE",
      "topic": "Two Pointers",
      "occurrences": 4,
      "distinctQuestions": 3,
      "status": "CONFIRMED_PATTERN",
      "confidence": "HIGH"
    }
  ],
  "emergingPatterns": [
    {
      "mistakeCode": "EDGE_CASE_EMPTY",
      "occurrences": 2,
      "status": "EMERGING",
      "confidence": "MEDIUM"
    }
  ]
}
```

### 2.9 Counterexample Challenge Generator (`counterexample`)

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/counterexamples` | User | Lists pending and solved challenges. |
| `POST` | `/api/v1/counterexamples/generate` | User | Creates a new challenge from a `submissionId` or `mistakePatternId`. |
| `POST` | `/api/v1/counterexamples/{id}/submit` | User (Owner) | Submits `{ predictedOutput, explanation }`; returns whether correct, the buggy vs. expected output, and educational explanation. |

### 2.10 Reverse AI Interviewer (`interviewer`)

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/interviews` | User | Starts a new interview session (`questionId`, `mode`). Returns opening prompt. |
| `GET` | `/api/v1/interviews` | User | Lists past and active sessions. |
| `GET` | `/api/v1/interviews/{sessionId}` | User (Owner) | Session details, message history, and final rubric (if completed). |
| `POST` | `/api/v1/interviews/{sessionId}/messages` | User (Owner) | Sends candidate message; returns AI interviewer's next probing question. |
| `POST` | `/api/v1/interviews/{sessionId}/end` | User (Owner) | Ends session and returns structured feedback rubric + overall score. |

### 2.11 Adaptive Learning Roadmap (`roadmap`)

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/roadmap/current` | User | Returns active roadmap with prioritized `roadmap_items` and plain-English reasons. |
| `POST` | `/api/v1/roadmap/generate` | User | Generates or refreshes roadmap using confirmed patterns, topic mastery, and user goal. |
| `PATCH` | `/api/v1/roadmap/items/{itemId}` | User (Owner) | Updates item status (`TODO`, `IN_PROGRESS`, `COMPLETED`, `SKIPPED`). |

### 2.12 Performance Analytics (`analytics`)

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/analytics/overview` | User | Summary cards: total solved, pass rate, active streak, confirmed weaknesses resolved. |
| `GET` | `/api/v1/analytics/topics` | User | Per-topic mastery scores, attempts, solved counts, and confidence badges. |
| `GET` | `/api/v1/analytics/trends?range=30d` | User | Time-series data for pass rate, mistakes per week, and hint usage. |

---

## 3. Internal AI Service API (`/internal/ai/v1`) — Spring Boot ↔ Python

Every request includes:
```http
X-Internal-API-Key: <AI_SERVICE_API_KEY>
Content-Type: application/json
```

| Method | Endpoint | Input Sent by Spring Boot | Validated JSON Returned by Python |
| :--- | :--- | :--- | :--- |
| `GET` | `/internal/ai/v1/health` | — | Service status & configured model name (never prints API key). |
| `POST` | `/internal/ai/v1/hints` | Question summary, current code, failed output (optional), `hintLevel` (1–3). | `{ hintText, focusArea, hintLevel }`. |
| `POST` | `/internal/ai/v1/analyze-mistake` | Problem statement, language, submitted code, verdict, failing test/error, allowed `mistake_types` codes. | `{ mistakes: [{ mistakeCode, severity, explanation, evidenceSnippet, confidenceScore }] }`. |
| `POST` | `/internal/ai/v1/generate-question` | Target topic, difficulty, confirmed mistake pattern summary, target level. | `{ title, description, difficulty, constraintsText, examples, starterCodes, sampleTests, hiddenTests }`. |
| `POST` | `/internal/ai/v1/generate-counterexample` | Problem statement, constraints, candidate's buggy code, failing context. | `{ inputData, suspectedExpectedOutput, suspectedBuggyOutput, explanation }`. *(Spring Boot verifies with Judge0 before finalizing!)* |
| `POST` | `/internal/ai/v1/interview/turn` | Problem statement, interview mode, candidate's latest message, recent transcript. | `{ reply, focusDimension, turnSignal }`. |
| `POST` | `/internal/ai/v1/interview/evaluate` | Full interview transcript and problem statement. | `{ overallScore, strengths, weaknesses, rubric: { communication, edgeCases, complexity, problemSolving }, nextSteps }`. |
| `POST` | `/internal/ai/v1/roadmap/recommend` | Weak topics, confirmed mistake patterns, recently solved questions, candidate goal. | `{ title, recommendations: [{ topicSlug, difficulty, mistakeCode, reason, priorityOrder }] }`. |

---

## 4. API Design Notes for Students

- **Why version APIs with `/v1`?** If you ever make a breaking change later, you can add `/v2` without breaking the existing frontend.
- **Why hide `hiddenTests`?** If the browser ever received hidden test expected outputs, a student could hardcode answers in the browser DevTools!
- **Why validate AI output against allowed `mistake_types`?** If Gemini invents a slightly different wording like `"off by one error"` vs `"off-by-one"`, counting patterns breaks. Passing the exact enum list (`OFF_BY_ONE`, etc.) and validating in Pydantic + Java keeps our analytics accurate.

