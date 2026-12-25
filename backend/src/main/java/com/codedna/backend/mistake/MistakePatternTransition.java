package com.codedna.backend.mistake;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "mistake_pattern_transitions")
public class MistakePatternTransition {

    @Id
    private UUID id;

    @Column(name = "pattern_id", nullable = false)
    private UUID patternId;

    @Column(name = "from_status", nullable = false, length = 30)
    private String fromStatus;

    @Column(name = "to_status", nullable = false, length = 30)
    private String toStatus;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "trigger_submission_id")
    private UUID triggerSubmissionId;

    @Column(name = "trigger_question_id")
    private UUID triggerQuestionId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public MistakePatternTransition() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getPatternId() {
        return patternId;
    }

    public void setPatternId(UUID patternId) {
        this.patternId = patternId;
    }

    public String getFromStatus() {
        return fromStatus;
    }

    public void setFromStatus(String fromStatus) {
        this.fromStatus = fromStatus;
    }

    public String getToStatus() {
        return toStatus;
    }

    public void setToStatus(String toStatus) {
        this.toStatus = toStatus;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public UUID getTriggerSubmissionId() {
        return triggerSubmissionId;
    }

    public void setTriggerSubmissionId(UUID triggerSubmissionId) {
        this.triggerSubmissionId = triggerSubmissionId;
    }

    public UUID getTriggerQuestionId() {
        return triggerQuestionId;
    }

    public void setTriggerQuestionId(UUID triggerQuestionId) {
        this.triggerQuestionId = triggerQuestionId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

