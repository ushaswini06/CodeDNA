-- ==========================================================
-- V5__init_ai_and_mistakes.sql
-- CodeDNA AI Hints, Code Reviews, Mistake Detective & Patterns
-- Leaves V1, V2, V3, and V4 completely untouched.
-- ==========================================================

-- Seed canonical mistake types matching FastAPI Gemini classifier
INSERT INTO mistake_types (code, name, category, description, remediation_tip) VALUES
    ('OFF_BY_ONE', 'Off-by-one boundary', 'INDEXING',
     'Loop or index boundary is shifted by 1, skipping an element or exceeding bounds.',
     'Verify inclusive vs exclusive bounds on small arrays (length 0, 1, 2).'),
    ('EDGE_CASE_EMPTY', 'Empty or single-element input', 'EDGE_CASE',
     'Solution fails on empty arrays, empty strings, or single-node inputs.',
     'Add explicit base-case guards before main traversal.'),
    ('NULL_OR_BOUNDS_ERROR', 'Null or out-of-bounds access', 'SAFETY',
     'Dereferencing null pointers or indexing outside valid collection boundaries.',
     'Check null/size preconditions before accessing elements or children.'),
    ('TIME_COMPLEXITY_SUBOPTIMAL', 'Suboptimal time complexity', 'COMPLEXITY',
     'Brute-force or nested iteration exceeds expected time constraints.',
     'Look for hashing, two pointers, sorting, or DP to reduce quadratic work.'),
    ('WRONG_DATA_STRUCTURE', 'Inappropriate data structure', 'DESIGN',
     'Chosen structure makes core lookup, ordering, or update operations inefficient or incorrect.',
     'Match operation frequencies (lookup vs order vs min/max) to HashMap, Heap, Stack, or Queue.'),
    ('LOGIC_ERROR', 'Algorithmic logic error', 'LOGIC',
     'Core state transition, condition, or invariant does not hold across test cases.',
     'Trace your algorithm step by step on a counterexample input.'),
    ('COMPILATION_OR_SYNTAX', 'Compilation or syntax error', 'SYNTAX',
     'Code fails to compile or parse due to syntax, type, or import errors.',
     'Check method signatures, types, and required imports before submitting.'),
    ('RUNTIME_EXCEPTION', 'Unhandled runtime exception', 'RUNTIME',
     'Execution crashes at runtime (division by zero, stack overflow, casting error).',
     'Guard divisors, recursion base cases, and type conversions.'),
    ('NONE', 'No mistake detected', 'NONE',
     'No conceptual or implementation mistake identified in this submission.',
     'Keep reinforcing clean edge-case checks and complexity analysis.')
ON CONFLICT (code) DO NOTHING;

CREATE TABLE ai_hints (
    id                 UUID         PRIMARY KEY,
    user_id            UUID         NOT NULL REFERENCES users(id)      ON DELETE CASCADE,
    question_id        UUID         NOT NULL REFERENCES questions(id)  ON DELETE CASCADE,
    submission_id      UUID                  REFERENCES submissions(id) ON DELETE SET NULL,
    hint_level         INT          NOT NULL,
    title              VARCHAR(160) NOT NULL,
    hint_text          TEXT         NOT NULL,
    focus_area         VARCHAR(120) NOT NULL,
    next_step_question TEXT         NOT NULL,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_ai_hints_level CHECK (hint_level BETWEEN 1 AND 3),
    CONSTRAINT uq_ai_hints_user_question_level UNIQUE (user_id, question_id, hint_level)
);

CREATE TABLE code_reviews (
    id                      UUID        PRIMARY KEY,
    user_id                 UUID        NOT NULL REFERENCES users(id)      ON DELETE CASCADE,
    question_id             UUID        NOT NULL REFERENCES questions(id)  ON DELETE CASCADE,
    submission_id           UUID                 REFERENCES submissions(id) ON DELETE SET NULL,
    language                VARCHAR(30) NOT NULL,
    correctness_assessment  TEXT        NOT NULL,
    time_complexity         VARCHAR(120) NOT NULL,
    space_complexity        VARCHAR(120) NOT NULL,
    readability_score       INT         NOT NULL,
    strengths_json          JSONB       NOT NULL DEFAULT '[]'::jsonb,
    edge_case_gaps_json     JSONB       NOT NULL DEFAULT '[]'::jsonb,
    improvements_json       JSONB       NOT NULL DEFAULT '[]'::jsonb,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_code_reviews_readability CHECK (readability_score BETWEEN 1 AND 10)
);

CREATE TABLE mistake_events (
    id              UUID          PRIMARY KEY,
    user_id         UUID          NOT NULL REFERENCES users(id)         ON DELETE CASCADE,
    submission_id   UUID          NOT NULL REFERENCES submissions(id)   ON DELETE CASCADE,
    question_id     UUID          NOT NULL REFERENCES questions(id)     ON DELETE CASCADE,
    topic_id        BIGINT                 REFERENCES topics(id)        ON DELETE SET NULL,
    mistake_type_id BIGINT        NOT NULL REFERENCES mistake_types(id) ON DELETE RESTRICT,
    explanation     TEXT          NOT NULL,
    evidence        TEXT          NOT NULL,
    confidence_score NUMERIC(4,3) NOT NULL,
    remediation_tip TEXT          NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_mistake_events_submission UNIQUE (submission_id)
);

CREATE TABLE mistake_patterns (
    id                         UUID        PRIMARY KEY,
    user_id                    UUID        NOT NULL REFERENCES users(id)         ON DELETE CASCADE,
    mistake_type_id            BIGINT      NOT NULL REFERENCES mistake_types(id) ON DELETE RESTRICT,
    topic_id                   BIGINT               REFERENCES topics(id)        ON DELETE SET NULL,
    occurrence_count           INT         NOT NULL DEFAULT 1,
    distinct_questions_count   INT         NOT NULL DEFAULT 1,
    consecutive_clean_attempts INT         NOT NULL DEFAULT 0,
    confidence_level           VARCHAR(20) NOT NULL DEFAULT 'LOW',
    status                     VARCHAR(30) NOT NULL DEFAULT 'OBSERVED',
    first_seen_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_seen_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_mistake_patterns_user_type_topic
        UNIQUE NULLS NOT DISTINCT (user_id, mistake_type_id, topic_id),
    CONSTRAINT chk_mistake_patterns_status
        CHECK (status IN ('OBSERVED', 'EMERGING', 'CONFIRMED_PATTERN', 'IMPROVING', 'MASTERED'))
);

CREATE TABLE mistake_pattern_questions (
    pattern_id  UUID NOT NULL REFERENCES mistake_patterns(id) ON DELETE CASCADE,
    question_id UUID NOT NULL REFERENCES questions(id)        ON DELETE CASCADE,
    PRIMARY KEY (pattern_id, question_id)
);

CREATE INDEX idx_ai_hints_user_question      ON ai_hints (user_id, question_id, hint_level);
CREATE INDEX idx_code_reviews_user_question  ON code_reviews (user_id, question_id, created_at DESC);
CREATE INDEX idx_mistake_events_user_time    ON mistake_events (user_id, created_at DESC);
CREATE INDEX idx_mistake_patterns_user_status ON mistake_patterns (user_id, status, occurrence_count DESC);

