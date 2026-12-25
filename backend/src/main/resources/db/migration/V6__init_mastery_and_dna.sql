-- ==========================================================
-- V6__init_mastery_and_dna.sql
-- CodeDNA Phase 5: Durable Outbox, Clean-Attempt Mastery,
-- Pattern Transitions & Evidence-Gated DNA Snapshots.
-- Leaves V1 through V5 completely untouched.
-- ==========================================================

CREATE TABLE submission_outbox (
    id              UUID        PRIMARY KEY,
    submission_id   UUID        NOT NULL UNIQUE REFERENCES submissions(id) ON DELETE CASCADE,
    user_id         UUID        NOT NULL REFERENCES users(id)             ON DELETE CASCADE,
    event_type      VARCHAR(40) NOT NULL DEFAULT 'SUBMISSION_POST_PROCESS',
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempt_count   INT         NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_error      TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    processed_at    TIMESTAMPTZ,

    CONSTRAINT chk_outbox_status
        CHECK (status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED')),
    CONSTRAINT chk_outbox_attempts_non_negative
        CHECK (attempt_count >= 0)
);

CREATE TABLE mistake_pattern_clean_questions (
    pattern_id    UUID        NOT NULL REFERENCES mistake_patterns(id) ON DELETE CASCADE,
    question_id   UUID        NOT NULL REFERENCES questions(id)        ON DELETE CASCADE,
    submission_id UUID        NOT NULL REFERENCES submissions(id)      ON DELETE CASCADE,
    solved_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (pattern_id, question_id)
);

CREATE TABLE mistake_pattern_transitions (
    id                    UUID        PRIMARY KEY,
    pattern_id            UUID        NOT NULL REFERENCES mistake_patterns(id) ON DELETE CASCADE,
    from_status           VARCHAR(30) NOT NULL,
    to_status             VARCHAR(30) NOT NULL,
    reason                TEXT        NOT NULL,
    trigger_submission_id UUID                 REFERENCES submissions(id)      ON DELETE SET NULL,
    trigger_question_id   UUID                 REFERENCES questions(id)        ON DELETE SET NULL,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE dna_snapshots (
    id                      UUID        PRIMARY KEY,
    user_id                 UUID        NOT NULL REFERENCES users(id)       ON DELETE CASCADE,
    submission_id           UUID        UNIQUE REFERENCES submissions(id)   ON DELETE SET NULL,
    overall_score           INT,
    dimensions_json         JSONB       NOT NULL DEFAULT '{}'::jsonb,
    total_attempts_analyzed INT         NOT NULL DEFAULT 0,
    captured_at             TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_outbox_pending_next
    ON submission_outbox (status, next_attempt_at)
    WHERE status IN ('PENDING', 'PROCESSING');
CREATE INDEX idx_pattern_transitions_pattern_time
    ON mistake_pattern_transitions (pattern_id, created_at DESC);
CREATE INDEX idx_dna_snapshots_user_time
    ON dna_snapshots (user_id, captured_at DESC);

