-- ==========================================================
-- V4__init_submissions.sql
-- CodeDNA Code Submissions & Judge0 Execution Results (PostgreSQL 16)
-- Leaves V1, V2, and V3 completely untouched.
-- ==========================================================

CREATE TABLE submissions (
    id                 UUID         PRIMARY KEY,
    user_id            UUID         NOT NULL REFERENCES users(id)     ON DELETE CASCADE,
    question_id        UUID         NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    language           VARCHAR(30)  NOT NULL,
    source_code        TEXT         NOT NULL,
    approach_notes     TEXT,
    status             VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    passed_tests       INT          NOT NULL DEFAULT 0,
    total_tests        INT          NOT NULL DEFAULT 0,
    runtime_ms         INT,
    memory_kb          INT,
    compile_output     TEXT,
    progress_recorded  BOOLEAN      NOT NULL DEFAULT false,
    submitted_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    completed_at       TIMESTAMPTZ,

    CONSTRAINT chk_submissions_status
        CHECK (status IN (
            'PENDING',
            'RUNNING',
            'ACCEPTED',
            'WRONG_ANSWER',
            'TIME_LIMIT_EXCEEDED',
            'COMPILATION_ERROR',
            'RUNTIME_ERROR',
            'EXECUTION_UNAVAILABLE'
        )),
    CONSTRAINT chk_submissions_passed_non_negative
        CHECK (passed_tests >= 0),
    CONSTRAINT chk_submissions_total_non_negative
        CHECK (total_tests >= 0)
);

CREATE TABLE submission_test_results (
    id            UUID        PRIMARY KEY,
    submission_id UUID        NOT NULL REFERENCES submissions(id) ON DELETE CASCADE,
    test_case_id  UUID        NOT NULL REFERENCES test_cases(id)  ON DELETE CASCADE,
    judge0_token  VARCHAR(100),
    is_hidden     BOOLEAN     NOT NULL DEFAULT true,
    status        VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    actual_output TEXT,
    stderr        TEXT,
    runtime_ms    INT,
    memory_kb     INT,
    order_index   INT         NOT NULL DEFAULT 0,

    CONSTRAINT chk_submission_test_status
        CHECK (status IN (
            'PENDING',
            'RUNNING',
            'PASSED',
            'FAILED',
            'TIME_LIMIT_EXCEEDED',
            'COMPILATION_ERROR',
            'RUNTIME_ERROR',
            'EXECUTION_UNAVAILABLE'
        ))
);

CREATE INDEX idx_submissions_user_question_time
    ON submissions (user_id, question_id, submitted_at DESC);
CREATE INDEX idx_submissions_user_time
    ON submissions (user_id, submitted_at DESC);
CREATE INDEX idx_submission_results_sub_order
    ON submission_test_results (submission_id, order_index ASC);

