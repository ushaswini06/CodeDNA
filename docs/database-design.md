# Database Design (PostgreSQL)

This document defines the relational database schema for CodeDNA. It is designed to be **normalized, easy to understand, and explicitly built for multi-attempt evidence tracking**—the backbone of the Adaptive Mistake-to-Mastery Engine.

---

## 1. Design Principles

1. **PostgreSQL is owned exclusively by Spring Boot.** The Python AI service never connects to the database directly.
2. **Use `BIGINT` identity (or `UUID`) primary keys consistently.** In this design we use `UUID` for user-facing/external IDs (so URLs like `/submissions/9b1deb...` don't leak how many users/submissions exist) and `BIGINT`/`SERIAL` or `UUID` for reference lookup tables like `topics` and `mistake_types`.
3. **Never overwrite history.** Every submission, hint, mistake event, and DNA snapshot is appended as its own row so we can genuinely measure **improvement over time**.
4. **Use `JSONB` sparingly and intentionally.** We use relational columns and foreign keys for anything we filter, join, or aggregate; `JSONB` is only for flexible nested structures (like starter code per language, example inputs/outputs, or interview turn rubrics).
5. **Timestamps everywhere.** All tables include `created_at` (and `updated_at` where rows change) stored in UTC (`TIMESTAMPTZ`).

---

## 2. Logical Entity Groups (19 Tables)

To keep the schema easy to study, tables are grouped into 5 domains:

1. **Users & Auth:** `users`
2. **Question Bank & Workspace:** `topics`, `questions`, `question_topics`, `test_cases`, `code_drafts`
3. **Submissions & Hints:** `submissions`, `submission_results`, `ai_hints`
4. **Adaptive Mistake-to-Mastery Engine & DNA:** `mistake_types`, `mistake_events`, `mistake_patterns`, `topic_mastery`, `dna_snapshots`, `counterexample_challenges`
5. **AI Interviewer & Roadmap:** `interview_sessions`, `interview_messages`, `learning_roadmaps`, `roadmap_items`

---

## 3. Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--o{ code_drafts : saves
    users ||--o{ submissions : submits
    users ||--o{ ai_hints : requests
    users ||--o{ mistake_events : triggers
    users ||--o{ mistake_patterns : accumulates
    users ||--o{ topic_mastery : tracks
    users ||--o{ dna_snapshots : records
    users ||--o{ counterexample_challenges : attempts
    users ||--o{ interview_sessions : joins
    users ||--o{ learning_roadmaps : follows

    questions ||--o{ question_topics : tagged_with
    topics ||--o{ question_topics : categorizes
    questions ||--o{ test_cases : defines
    questions ||--o{ code_drafts : drafted_for
    questions ||--o{ submissions : solved_by
    questions ||--o{ ai_hints : hinted_for
    questions ||--o{ counterexample_challenges : challenged_on
    questions ||--o{ interview_sessions : discussed_in

    submissions ||--o{ submission_results : produces
    test_cases ||--o{ submission_results : evaluated_in
    submissions ||--o{ mistake_events : analyzed_for
    submissions ||--o{ counterexample_challenges : inspires
    submissions ||--o{ ai_hints : context_for

    mistake_types ||--o{ mistake_events : classifies
    mistake_types ||--o{ mistake_patterns : aggregates
    topics ||--o{ mistake_events : relates_to
    topics ||--o{ mistake_patterns : scoped_to
    topics ||--o{ topic_mastery : measured_in
    mistake_patterns ||--o{ counterexample_challenges : targeted_by

    interview_sessions ||--o{ interview_messages : contains

    learning_roadmaps ||--o{ roadmap_items : includes
    questions ||--o{ roadmap_items : recommends
    topics ||--o{ roadmap_items : reinforces
    mistake_patterns ||--o{ roadmap_items : addresses
```

---

## 4. Detailed Table Specifications

### 4.1 Users & Auth

#### `users`
Stores candidate and admin accounts.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | Generated UUID. |
| `username` | `VARCHAR(50)` | UNIQUE, NOT NULL | Display handle. |
| `email` | `VARCHAR(255)` | UNIQUE, NOT NULL | Login identifier (lowercased). |
| `password_hash` | `VARCHAR(255)` | NOT NULL | BCrypt hash (never plain text). |
| `full_name` | `VARCHAR(120)` | NOT NULL | Candidate name. |
| `role` | `VARCHAR(20)` | NOT NULL, DEFAULT `'USER'` | `USER` or `ADMIN`. |
| `target_level` | `VARCHAR(30)` | DEFAULT `'INTERN_NEW_GRAD'` | e.g., `BEGINNER`, `INTERN_NEW_GRAD`, `SDE1`, `SDE2`. |
| `preferred_language` | `VARCHAR(30)` | DEFAULT `'java'` | Default language in Monaco Editor. |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | Account creation time. |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL | Last profile update. |

---

### 4.2 Question Bank & Workspace

#### `topics`
Canonical DSA topics used for filtering, DNA profiling, and roadmaps.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `BIGSERIAL` | PK | Numeric lookup ID. |
| `name` | `VARCHAR(80)` | UNIQUE, NOT NULL | e.g., `Arrays`, `Two Pointers`, `Dynamic Programming`. |
| `slug` | `VARCHAR(80)` | UNIQUE, NOT NULL | e.g., `two-pointers`. |
| `description` | `TEXT` | | Beginner-friendly topic summary. |
| `difficulty_order` | `INT` | NOT NULL, DEFAULT `0` | Suggested learning order. |

#### `questions`
Curated and AI-generated coding problems.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `title` | `VARCHAR(200)` | NOT NULL | e.g., `Valid Palindrome II`. |
| `slug` | `VARCHAR(220)` | UNIQUE, NOT NULL | URL-friendly slug. |
| `description` | `TEXT` | NOT NULL | Markdown problem statement. |
| `difficulty` | `VARCHAR(15)` | NOT NULL | `EASY`, `MEDIUM`, `HARD`. |
| `time_limit_ms` | `INT` | NOT NULL, DEFAULT `2000` | Passed to Judge0. |
| `memory_limit_kb` | `INT` | NOT NULL, DEFAULT `262144` | 256 MB default, passed to Judge0. |
| `constraints_text` | `TEXT` | | Input size & value constraints. |
| `examples_json` | `JSONB` | | Array of `{input, output, explanation}`. |
| `starter_codes_json` | `JSONB` | | Map of language → starter template (e.g., `{"java": "...", "python": "..."}`). |
| `source` | `VARCHAR(20)` | NOT NULL, DEFAULT `'CURATED'` | `CURATED` or `AI_GENERATED`. |
| `is_published` | `BOOLEAN` | NOT NULL, DEFAULT `true` | `false` for private/draft/personalized AI questions. |
| `created_by_user_id` | `UUID` | FK → `users.id`, NULLABLE | Owner for personalized AI-generated questions or admin author. |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL | |

#### `question_topics` (Join Table — Many-to-Many)
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `question_id` | `UUID` | PK, FK → `questions.id` | |
| `topic_id` | `BIGINT` | PK, FK → `topics.id` | |

#### `test_cases`
Sample and hidden test cases evaluated in Judge0.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `question_id` | `UUID` | FK → `questions.id`, NOT NULL | Cascades on delete. |
| `input_data` | `TEXT` | NOT NULL | Standard input passed to Judge0. |
| `expected_output` | `TEXT` | NOT NULL | Expected trimmed stdout. |
| `is_hidden` | `BOOLEAN` | NOT NULL, DEFAULT `true` | Hidden tests are never returned to the frontend! |
| `order_index` | `INT` | NOT NULL, DEFAULT `0` | Display order for sample tests. |

#### `code_drafts`
Auto-saves candidate work in progress inside Monaco Editor.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | FK → `users.id`, NOT NULL | |
| `question_id` | `UUID` | FK → `questions.id`, NOT NULL | |
| `language` | `VARCHAR(30)` | NOT NULL | e.g., `java`, `python`, `cpp`. |
| `code` | `TEXT` | NOT NULL | Latest draft code. |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL | |
| *(unique)* | | `UNIQUE(user_id, question_id, language)` | One active draft per user/question/language. |

---

### 4.3 Submissions & Hints

#### `submissions`
Immutable record of every "Submit" attempt.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | FK → `users.id`, NOT NULL | |
| `question_id` | `UUID` | FK → `questions.id`, NOT NULL | |
| `language` | `VARCHAR(30)` | NOT NULL | Language submitted. |
| `source_code` | `TEXT` | NOT NULL | Exact snapshot of submitted code. |
| `status` | `VARCHAR(30)` | NOT NULL | `PENDING`, `RUNNING`, `ACCEPTED`, `WRONG_ANSWER`, `TIME_LIMIT_EXCEEDED`, `MEMORY_LIMIT_EXCEEDED`, `RUNTIME_ERROR`, `COMPILE_ERROR`, `INTERNAL_ERROR`, `EXECUTION_UNAVAILABLE`. |
| `passed_tests` | `INT` | NOT NULL, DEFAULT `0` | |
| `total_tests` | `INT` | NOT NULL, DEFAULT `0` | |
| `runtime_ms` | `INT` | NULLABLE | Average or max runtime across tests. |
| `memory_kb` | `INT` | NULLABLE | Max memory reported by Judge0. |
| `judge0_token` | `VARCHAR(120)` | NULLABLE | Optional batch/primary Judge0 reference token (per-test tokens live in `submission_results`). |
| `poll_attempts` | `INT` | NOT NULL, DEFAULT `0` | Number of times Spring Boot has polled Judge0 for completion. |
| `retry_count` | `INT` | NOT NULL, DEFAULT `0` | Bounded transient-failure retries sent to Judge0 (never retried for candidate code errors). |
| `error_message` | `TEXT` | NULLABLE | Compiler/runtime error summary, or safe infrastructure error note. |
| `approach_notes` | `TEXT` | NULLABLE | Optional note from candidate explaining their idea. |
| `submitted_at` | `TIMESTAMPTZ` | NOT NULL | When the candidate clicked Submit. |
| `completed_at` | `TIMESTAMPTZ` | NULLABLE | When evaluation reached a final status (or timed out). |

#### `submission_results`
Per-test-case result for each submission.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `submission_id` | `UUID` | FK → `submissions.id`, NOT NULL | |
| `test_case_id` | `UUID` | FK → `test_cases.id`, NOT NULL | |
| `status` | `VARCHAR(30)` | NOT NULL | `PENDING`, `RUNNING`, `PASSED`, `WRONG_ANSWER`, `TLE`, `MLE`, `RUNTIME_ERROR`, `COMPILE_ERROR`, `INTERNAL_ERROR`. |
| `judge0_token` | `VARCHAR(120)` | NULLABLE | Unique Judge0 submission token for this test case (used for async polling). |
| `actual_output` | `TEXT` | NULLABLE | Only returned to frontend for non-hidden test cases. |
| `runtime_ms` | `INT` | NULLABLE | |
| `memory_kb` | `INT` | NULLABLE | |
| `stderr` | `TEXT` | NULLABLE | Truncated error text for safety. |

#### `ai_hints`
Logs progressive hints given to a candidate so we track independence and avoid repeating hints.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | FK → `users.id`, NOT NULL | |
| `question_id` | `UUID` | FK → `questions.id`, NOT NULL | |
| `submission_id` | `UUID` | FK → `submissions.id`, NULLABLE | Optional failed attempt context. |
| `hint_level` | `INT` | NOT NULL | `1` (conceptual nudge), `2` (approach), `3` (detailed step). |
| `hint_text` | `TEXT` | NOT NULL | AI-generated hint. |
| `code_snapshot` | `TEXT` | NULLABLE | User code when hint was requested. |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | |

---

### 4.4 Adaptive Mistake-to-Mastery Engine & Problem-Solving DNA

#### `mistake_types`
Seeded dictionary of standardized mistake categories so AI findings can be counted reliably.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `BIGSERIAL` | PK | |
| `code` | `VARCHAR(60)` | UNIQUE, NOT NULL | e.g., `OFF_BY_ONE`, `EDGE_CASE_EMPTY`, `MISSING_BASE_CASE`, `TIME_COMPLEXITY`, `INTEGER_OVERFLOW`, `WRONG_DATA_STRUCTURE`, `MUTATION_BUG`, `LOGIC_ERROR`. |
| `name` | `VARCHAR(100)` | NOT NULL | Human-friendly label. |
| `category` | `VARCHAR(40)` | NOT NULL | `IMPLEMENTATION`, `EDGE_CASE`, `COMPLEXITY`, `CONCEPTUAL`, `LANGUAGE_SYNTAX`. |
| `description` | `TEXT` | NOT NULL | Short explanation for students. |
| `remediation_tip` | `TEXT` | NOT NULL | Actionable tip shown on DNA dashboard. |

#### `mistake_events`
One individual mistake detected in a specific submission (**raw evidence**).
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | FK → `users.id`, NOT NULL | |
| `submission_id` | `UUID` | FK → `submissions.id`, NOT NULL | Which attempt caused it. |
| `question_id` | `UUID` | FK → `questions.id`, NOT NULL | |
| `mistake_type_id` | `BIGINT` | FK → `mistake_types.id`, NOT NULL | Canonical category. |
| `topic_id` | `BIGINT` | FK → `topics.id`, NULLABLE | Primary topic involved. |
| `severity` | `VARCHAR(15)` | NOT NULL | `LOW`, `MEDIUM`, `HIGH`. |
| `explanation` | `TEXT` | NOT NULL | Clear beginner-friendly explanation from AI Detective. |
| `evidence_snippet` | `TEXT` | NULLABLE | Relevant lines of the user's code. |
| `confidence_score` | `DECIMAL(4,3)` | NOT NULL | AI classifier confidence (`0.000`–`1.000`). |
| `detected_at` | `TIMESTAMPTZ` | NOT NULL | |

#### `mistake_patterns`
Aggregated evidence across **multiple attempts** (**pattern memory**).
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | FK → `users.id`, NOT NULL | |
| `mistake_type_id` | `BIGINT` | FK → `mistake_types.id`, NOT NULL | |
| `topic_id` | `BIGINT` | FK → `topics.id`, NULLABLE | Can be topic-specific or global. |
| `occurrence_count` | `INT` | NOT NULL, DEFAULT `1` | Total `mistake_events` recorded for this pattern (recomputed or updated atomically). |
| `distinct_questions_count` | `INT` | NOT NULL, DEFAULT `1` | Count of genuinely different `question_id` values in `mistake_events` (never incremented blindly!). |
| `consecutive_clean_attempts` | `INT` | NOT NULL, DEFAULT `0` | Count of distinct **relevant** questions solved cleanly since the last mistake (see Mastery Validation below). |
| `confidence_level` | `VARCHAR(15)` | NOT NULL | `LOW`, `MEDIUM`, `HIGH`. |
| `status` | `VARCHAR(25)` | NOT NULL | `OBSERVED`, `EMERGING`, `CONFIRMED_PATTERN`, `IMPROVING`, `MASTERED`. |
| `first_seen_at` | `TIMESTAMPTZ` | NOT NULL | |
| `last_seen_at` | `TIMESTAMPTZ` | NOT NULL | |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL | |
| *(unique)* | | `UNIQUE NULLS NOT DISTINCT (user_id, mistake_type_id, topic_id)` | Prevents duplicate **global** rows where `topic_id IS NULL` (PostgreSQL 15+). See Section 4.4.1 below. |

##### 4.4.1 Handling Nullable `topic_id` Uniqueness in PostgreSQL
In standard SQL (and PostgreSQL before version 15), a normal `UNIQUE(user_id, mistake_type_id, topic_id)` constraint treats every `NULL` as **different** from every other `NULL`. That means PostgreSQL would accidentally allow multiple duplicate global pattern rows like `(user=U1, mistake=OFF_BY_ONE, topic=NULL)`.

Because CodeDNA targets **PostgreSQL 16**, use **`NULLS NOT DISTINCT`**:
```sql
ALTER TABLE mistake_patterns
ADD CONSTRAINT uq_mistake_patterns_user_mistake_topic
UNIQUE NULLS NOT DISTINCT (user_id, mistake_type_id, topic_id);
```
> **Alternative (if ever deployed on PostgreSQL < 15):** Create two **partial unique indexes**:
> ```sql
> CREATE UNIQUE INDEX uq_mistake_patterns_scoped
> ON mistake_patterns (user_id, mistake_type_id, topic_id)
> WHERE topic_id IS NOT NULL;
>
> CREATE UNIQUE INDEX uq_mistake_patterns_global
> ON mistake_patterns (user_id, mistake_type_id)
> WHERE topic_id IS NULL;
> ```
Either approach guarantees **at most one** pattern row per `(user, mistake_type, topic)`—including global patterns where `topic_id IS NULL`.

##### 4.4.2 Distinct Question Tracking Strategy (Why We Don't Just `++`)
If our Java code naively ran `distinct_questions_count = distinct_questions_count + 1` on every mistake, submitting the same buggy question 3 times would falsely report `distinct_questions_count = 3` and prematurely trigger `CONFIRMED_PATTERN`.

Instead, whenever a new `mistake_event` is saved inside the same database transaction, Spring Boot recomputes the exact count directly from `mistake_events`:
```sql
SELECT
    COUNT(*) AS occurrence_count,
    COUNT(DISTINCT question_id) AS distinct_questions_count
FROM mistake_events
WHERE user_id = :userId
  AND mistake_type_id = :mistakeTypeId
  AND topic_id IS NOT DISTINCT FROM :topicId;
```
**Why this beginner-friendly strategy works so well:**
- **Always accurate:** `COUNT(DISTINCT question_id)` automatically ignores repeated retries of the same question.
- **No extra join table needed:** `mistake_events` is already the single source of truth.
- **Handles `NULL` safely:** `IS NOT DISTINCT FROM` treats `NULL = NULL` as true, matching our `UNIQUE NULLS NOT DISTINCT` constraint.
- **Fast:** Supported by the composite index on `mistake_events(user_id, mistake_type_id, topic_id, question_id)`.
- **Self-healing:** If a mistake event is ever corrected or removed, recomputing keeps counts consistent.

##### 4.4.3 Clean Attempt Evidence Rule (Avoiding False Mastery)
To track `consecutive_clean_attempts` accurately **without adding complex infrastructure**, we define a **clean attempt** strictly as a **relevant, distinct, accepted submission** after `last_seen_at` where the mistake did **not** recur:
- **Reuses existing tables:** Spring Boot queries `submissions` joined with `question_topics` (and checks `roadmap_items` or `counterexample_challenges` when applicable) after `last_seen_at`, counting `COUNT(DISTINCT s.question_id)` for relevant `ACCEPTED` submissions that produced **no** `mistake_event` for that `mistake_type_id`.
- **Same-question spam blocked:** Submitting the exact same already-accepted question 3 times only counts as `1` clean question, not `3`.
- **Unrelated questions blocked:** Solving a `Hash Maps` problem does **not** count as mastery evidence for a `Two Pointers` `OFF_BY_ONE` pattern.
- **Infrastructure errors excluded:** `INTERNAL_ERROR` or `EXECUTION_UNAVAILABLE` never increments or resets `consecutive_clean_attempts`.

#### `topic_mastery`
Current mastery state per user and DSA topic.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | FK → `users.id`, NOT NULL | |
| `topic_id` | `BIGINT` | FK → `topics.id`, NOT NULL | |
| `attempts_count` | `INT` | NOT NULL, DEFAULT `0` | Total submissions on this topic. |
| `solved_count` | `INT` | NOT NULL, DEFAULT `0` | Unique questions solved. |
| `pass_rate` | `DECIMAL(5,2)` | NOT NULL, DEFAULT `0.00` | Percentage (`0.00`–`100.00`). |
| `avg_time_ms` | `INT` | NULLABLE | Average runtime on accepted attempts. |
| `mastery_score` | `DECIMAL(5,2)` | NOT NULL, DEFAULT `0.00` | Weighted score (`0.00`–`100.00`). |
| `confidence_level` | `VARCHAR(15)` | NOT NULL, DEFAULT `'LOW'` | `LOW` until `>= 3` attempts. |
| `status` | `VARCHAR(20)` | NOT NULL, DEFAULT `'INSUFFICIENT_DATA'` | `INSUFFICIENT_DATA`, `NEEDS_WORK`, `DEVELOPING`, `STRONG`, `MASTERED`. |
| `last_attempted_at` | `TIMESTAMPTZ` | NULLABLE | |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL | |
| *(unique)* | | `UNIQUE(user_id, topic_id)` | |

#### `dna_snapshots`
Periodic snapshots of a user's Problem-Solving DNA so charts show real growth over weeks.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | FK → `users.id`, NOT NULL | |
| `snapshot_date` | `DATE` | NOT NULL | One snapshot per day/week. |
| `overall_score` | `DECIMAL(5,2)` | NOT NULL | Composite readiness score (`0–100`). |
| `evidence_attempts_count` | `INT` | NOT NULL | How many attempts informed this snapshot. |
| `profile_json` | `JSONB` | NOT NULL | Snapshot of dimension scores (edge cases, complexity, debugging, consistency, hint independence). |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | |
| *(unique)* | | `UNIQUE(user_id, snapshot_date)` | |

#### `counterexample_challenges`
Targeted mini-challenges where the candidate predicts why their buggy code fails on a small input.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | FK → `users.id`, NOT NULL | |
| `question_id` | `UUID` | FK → `questions.id`, NOT NULL | |
| `submission_id` | `UUID` | FK → `submissions.id`, NULLABLE | Buggy attempt that triggered it. |
| `mistake_pattern_id` | `UUID` | FK → `mistake_patterns.id`, NULLABLE | Optional link to recurring pattern. |
| `input_data` | `TEXT` | NOT NULL | Minimal failing input. |
| `expected_output` | `TEXT` | NOT NULL | Correct output (verified via Judge0 when possible). |
| `buggy_output` | `TEXT` | NOT NULL | Actual output of user's buggy code. |
| `explanation` | `TEXT` | NOT NULL | Shown *after* user attempts the challenge. |
| `user_predicted_output` | `TEXT` | NULLABLE | User's answer. |
| `user_explanation` | `TEXT` | NULLABLE | User's reasoning. |
| `is_solved` | `BOOLEAN` | NOT NULL, DEFAULT `false` | |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | |
| `resolved_at` | `TIMESTAMPTZ` | NULLABLE | |

---

### 4.5 Reverse AI Interviewer & Adaptive Learning Roadmap

#### `interview_sessions`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | FK → `users.id`, NOT NULL | |
| `question_id` | `UUID` | FK → `questions.id`, NOT NULL | Problem being discussed. |
| `mode` | `VARCHAR(30)` | NOT NULL | `REVERSE_INTERVIEW` (AI probes your thinking) or `MOCK_TECHNICAL`. |
| `status` | `VARCHAR(20)` | NOT NULL | `ACTIVE`, `COMPLETED`, `ABANDONED`. |
| `overall_score` | `DECIMAL(5,2)` | NULLABLE | Final score (`0–100`) set on completion. |
| `feedback_summary` | `JSONB` | NULLABLE | Structured rubric (communication, edge cases, complexity, strengths, next steps). |
| `started_at` | `TIMESTAMPTZ` | NOT NULL | |
| `ended_at` | `TIMESTAMPTZ` | NULLABLE | |

#### `interview_messages`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `session_id` | `UUID` | FK → `interview_sessions.id`, NOT NULL | |
| `sender_role` | `VARCHAR(20)` | NOT NULL | `CANDIDATE`, `INTERVIEWER`, `SYSTEM`. |
| `content` | `TEXT` | NOT NULL | Chat message text. |
| `evaluation_json` | `JSONB` | NULLABLE | Optional per-turn rubric signal from AI. |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | |

#### `learning_roadmaps`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | FK → `users.id`, NOT NULL | |
| `title` | `VARCHAR(150)` | NOT NULL | e.g., `4-Week Edge Case & DP Recovery Plan`. |
| `goal` | `VARCHAR(120)` | | Target interview role/goal. |
| `status` | `VARCHAR(20)` | NOT NULL | `ACTIVE`, `COMPLETED`, `ARCHIVED`. |
| `generated_at` | `TIMESTAMPTZ` | NOT NULL | |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL | |

#### `roadmap_items`
Ordered action items inside a roadmap.
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | |
| `roadmap_id` | `UUID` | FK → `learning_roadmaps.id`, NOT NULL | |
| `question_id` | `UUID` | FK → `questions.id`, NOT NULL | Recommended practice question. |
| `topic_id` | `BIGINT` | FK → `topics.id`, NOT NULL | Target topic. |
| `mistake_pattern_id` | `UUID` | FK → `mistake_patterns.id`, NULLABLE | Why this item was picked (if tied to a confirmed mistake). |
| `reason` | `TEXT` | NOT NULL | Beginner-friendly "Why this question?" explanation. |
| `priority_order` | `INT` | NOT NULL | `1, 2, 3...` |
| `status` | `VARCHAR(20)` | NOT NULL | `TODO`, `IN_PROGRESS`, `COMPLETED`, `SKIPPED`. |
| `completed_at` | `TIMESTAMPTZ` | NULLABLE | |

---

## 5. Key Indexes (Performance)

Indexes help PostgreSQL find rows quickly without scanning entire tables:

- `submissions(user_id, submitted_at DESC)` — fast submission history & streak analytics.
- `submissions(user_id, question_id, status)` — fast check of solved/attempted questions.
- `submissions(status, submitted_at ASC) WHERE status IN ('PENDING', 'RUNNING')` — fast partial index for the Judge0 background poller (scans only in-flight submissions!).
- `mistake_events(user_id, detected_at DESC)` — recent mistake timeline.
- `mistake_events(user_id, mistake_type_id, topic_id, question_id)` — fast exact `COUNT(*)` and `COUNT(DISTINCT question_id)` recomputation.
- `mistake_patterns(user_id, status)` — instant lookup of `CONFIRMED_PATTERN` items for the engine.
- `topic_mastery(user_id, mastery_score)` — fast weak-topic ranking for roadmaps.
- `interview_messages(session_id, created_at ASC)` — ordered chat history loading.
- `roadmap_items(roadmap_id, priority_order ASC)` — ordered roadmap rendering.
- `questions(difficulty, is_published)` — fast question bank filtering.

---

## 6. How Multi-Attempt Evidence Works (Example Walkthrough)

Imagine a student solves 4 Array/Two-Pointer problems:
1. **Attempt 1 (Question A):** Off-by-one bug (`i <= n`).
   - `mistake_events`: +1 row (`OFF_BY_ONE`).
   - `mistake_patterns`: `occurrence_count = 1`, `distinct_questions_count = 1`, `status = OBSERVED`, `confidence = LOW`.
   - **UI says:** *"One slip-up noticed—no worries yet!"*
2. **Attempt 2 (Question A retry):** Same off-by-one bug.
   - `mistake_patterns`: `occurrence_count = 2`, `distinct_questions_count = 1`, `status = EMERGING`, `confidence = MEDIUM`.
   - Still NOT called a confirmed global weakness because it only happened on one question.
3. **Attempt 3 (Question B):** Off-by-one bug again.
   - `mistake_patterns`: `occurrence_count = 3`, `distinct_questions_count = 2`, `status = CONFIRMED_PATTERN`, `confidence = HIGH`.
   - **Engine reacts:** Suggests a **Counterexample Challenge** and inserts a boundary-check practice problem into `roadmap_items`.
4. **Attempt on an Unrelated Topic (Question X — Basic Hash Map):** Passed cleanly (`ACCEPTED`).
   - Because Question X does **not** belong to the `Two Pointers` topic (and wasn't linked to this pattern), it does **not** increment `consecutive_clean_attempts` (`stays 0`).
5. **Attempts 4, 5, 6 (Questions C, D, E — all relevant `Two Pointers` questions):** Passed cleanly (`ACCEPTED`) with no off-by-one bug!
   - Re-submitting Question C twice would still only count **once**.
   - Across the 3 genuinely different relevant questions C, D, and E, `consecutive_clean_attempts` rises to `3`.
   - `status` moves `CONFIRMED_PATTERN` → `IMPROVING` → `MASTERED`.
   - `dna_snapshots` captures the upward jump for the Analytics chart!

