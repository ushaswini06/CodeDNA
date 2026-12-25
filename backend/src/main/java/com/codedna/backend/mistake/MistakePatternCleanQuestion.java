package com.codedna.backend.mistake;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "mistake_pattern_clean_questions")
public class MistakePatternCleanQuestion {

    @EmbeddedId
    private Key id;

    @Column(name = "submission_id", nullable = false)
    private UUID submissionId;

    @Column(name = "solved_at", nullable = false)
    private Instant solvedAt = Instant.now();

    public MistakePatternCleanQuestion() {
    }

    public MistakePatternCleanQuestion(UUID patternId, UUID questionId, UUID submissionId, Instant solvedAt) {
        this.id = new Key(patternId, questionId);
        this.submissionId = submissionId;
        this.solvedAt = solvedAt != null ? solvedAt : Instant.now();
    }

    public Key getId() {
        return id;
    }

    public UUID getSubmissionId() {
        return submissionId;
    }

    public Instant getSolvedAt() {
        return solvedAt;
    }

    @Embeddable
    public record Key(
            @Column(name = "pattern_id") UUID patternId,
            @Column(name = "question_id") UUID questionId
    ) implements Serializable {
    }
}

