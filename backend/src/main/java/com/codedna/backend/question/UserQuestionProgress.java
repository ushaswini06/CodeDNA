package com.codedna.backend.question;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Per-user summary progress row. Missing row is always treated as UNSOLVED.
 * Once status reaches SOLVED, later failed attempts must NEVER downgrade it to ATTEMPTED.
 */
@Entity
@Table(name = "user_question_progress")
public class UserQuestionProgress {

    @EmbeddedId
    private UserQuestionKey id;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProgressStatus status = ProgressStatus.UNSOLVED;

    @Column(name = "attempts_count", nullable = false)
    private int attemptsCount;

    @Column(name = "last_verdict", length = 30)
    private String lastVerdict;

    @Column(name = "last_attempted_at")
    private Instant lastAttemptedAt;

    @Column(name = "solved_at")
    private Instant solvedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public UserQuestionProgress() {
    }

    public UserQuestionProgress(UserQuestionKey id) {
        this.id = id;
    }

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = Instant.now();
    }

    public UserQuestionKey getId() {
        return id;
    }

    public void setId(UserQuestionKey id) {
        this.id = id;
    }

    public ProgressStatus getStatus() {
        return status;
    }

    public void setStatus(ProgressStatus status) {
        this.status = status;
    }

    public int getAttemptsCount() {
        return attemptsCount;
    }

    public void setAttemptsCount(int attemptsCount) {
        this.attemptsCount = attemptsCount;
    }

    public String getLastVerdict() {
        return lastVerdict;
    }

    public void setLastVerdict(String lastVerdict) {
        this.lastVerdict = lastVerdict;
    }

    public Instant getLastAttemptedAt() {
        return lastAttemptedAt;
    }

    public void setLastAttemptedAt(Instant lastAttemptedAt) {
        this.lastAttemptedAt = lastAttemptedAt;
    }

    public Instant getSolvedAt() {
        return solvedAt;
    }

    public void setSolvedAt(Instant solvedAt) {
        this.solvedAt = solvedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}

