package com.codedna.backend.submission;

public enum SubmissionStatus {
    PENDING,
    RUNNING,
    ACCEPTED,
    WRONG_ANSWER,
    TIME_LIMIT_EXCEEDED,
    COMPILATION_ERROR,
    RUNTIME_ERROR,
    EXECUTION_UNAVAILABLE;

    public boolean isTerminal() {
        return this != PENDING && this != RUNNING;
    }

    public boolean countsTowardProgress() {
        return isTerminal() && this != EXECUTION_UNAVAILABLE;
    }
}

