-- ==========================================================
-- V2__init_question_bank.sql
-- CodeDNA DSA Question Bank schema (PostgreSQL 16)
-- Leaves V1__init_foundation.sql completely untouched.
-- ==========================================================

CREATE TABLE questions (
    id                 UUID         PRIMARY KEY,
    title              VARCHAR(200) NOT NULL,
    slug               VARCHAR(220) NOT NULL UNIQUE,
    description        TEXT         NOT NULL,
    difficulty         VARCHAR(15)  NOT NULL,
    time_limit_ms      INT          NOT NULL DEFAULT 2000,
    memory_limit_kb    INT          NOT NULL DEFAULT 262144,
    constraints_text   TEXT,
    examples_json      JSONB        NOT NULL DEFAULT '[]'::jsonb,
    starter_codes_json JSONB        NOT NULL DEFAULT '{}'::jsonb,
    source             VARCHAR(20)  NOT NULL DEFAULT 'CURATED',
    is_published       BOOLEAN      NOT NULL DEFAULT true,
    created_by_user_id UUID                  REFERENCES users(id) ON DELETE SET NULL,
    search_vector      TSVECTOR     GENERATED ALWAYS AS (
        to_tsvector('english', coalesce(title, '') || ' ' || coalesce(description, ''))
    ) STORED,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_questions_difficulty
        CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    CONSTRAINT chk_questions_source
        CHECK (source IN ('CURATED', 'AI_GENERATED')),
    CONSTRAINT chk_questions_time_limit_positive
        CHECK (time_limit_ms > 0),
    CONSTRAINT chk_questions_memory_limit_positive
        CHECK (memory_limit_kb > 0)
);

CREATE TABLE question_topics (
    question_id UUID   NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    topic_id    BIGINT NOT NULL REFERENCES topics(id)    ON DELETE RESTRICT,
    PRIMARY KEY (question_id, topic_id)
);

CREATE TABLE test_cases (
    id              UUID    PRIMARY KEY,
    question_id     UUID    NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    input_data      TEXT    NOT NULL,
    expected_output TEXT    NOT NULL,
    -- Fail-safe default: hidden unless explicitly marked as a public sample.
    is_hidden       BOOLEAN NOT NULL DEFAULT true,
    order_index     INT     NOT NULL DEFAULT 0
);

CREATE TABLE user_question_bookmarks (
    user_id     UUID        NOT NULL REFERENCES users(id)     ON DELETE CASCADE,
    question_id UUID        NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, question_id)
);

CREATE TABLE user_question_progress (
    user_id           UUID        NOT NULL REFERENCES users(id)     ON DELETE CASCADE,
    question_id       UUID        NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    status            VARCHAR(20) NOT NULL DEFAULT 'UNSOLVED',
    attempts_count    INT         NOT NULL DEFAULT 0,
    last_verdict      VARCHAR(30),
    last_attempted_at TIMESTAMPTZ,
    solved_at         TIMESTAMPTZ,
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, question_id),

    CONSTRAINT chk_progress_status
        CHECK (status IN ('UNSOLVED', 'ATTEMPTED', 'SOLVED')),
    CONSTRAINT chk_progress_attempts_non_negative
        CHECK (attempts_count >= 0)
);

-- Scalability & query indexes
CREATE INDEX idx_questions_difficulty_published ON questions (difficulty, is_published);
CREATE INDEX idx_questions_source_published     ON questions (source, is_published);
CREATE INDEX idx_questions_search_vector        ON questions USING GIN (search_vector);
CREATE INDEX idx_question_topics_topic          ON question_topics (topic_id, question_id);
CREATE INDEX idx_test_cases_question_hidden     ON test_cases (question_id, is_hidden, order_index);
CREATE INDEX idx_bookmarks_user_created         ON user_question_bookmarks (user_id, created_at DESC);
CREATE INDEX idx_progress_user_status           ON user_question_progress (user_id, status);

