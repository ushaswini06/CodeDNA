-- ==========================================================
-- V1__init_foundation.sql
-- CodeDNA core foundation schema (PostgreSQL 16)
-- Reference: docs/database-design.md
-- No fake users, passwords, or secrets are inserted here.
-- ==========================================================

CREATE TABLE users (
    id                 UUID         PRIMARY KEY,
    username           VARCHAR(50)  NOT NULL UNIQUE,
    email              VARCHAR(255) NOT NULL UNIQUE,
    password_hash      VARCHAR(255) NOT NULL,
    full_name          VARCHAR(120) NOT NULL,
    role               VARCHAR(20)  NOT NULL DEFAULT 'USER',
    target_level       VARCHAR(30)           DEFAULT 'INTERN_NEW_GRAD',
    preferred_language VARCHAR(30)           DEFAULT 'java',
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE topics (
    id               BIGSERIAL    PRIMARY KEY,
    name             VARCHAR(80)  NOT NULL UNIQUE,
    slug             VARCHAR(80)  NOT NULL UNIQUE,
    description      TEXT,
    difficulty_order INT          NOT NULL DEFAULT 0
);

CREATE TABLE mistake_types (
    id              BIGSERIAL    PRIMARY KEY,
    code            VARCHAR(60)  NOT NULL UNIQUE,
    name            VARCHAR(100) NOT NULL,
    category        VARCHAR(40)  NOT NULL,
    description     TEXT         NOT NULL,
    remediation_tip TEXT         NOT NULL
);

