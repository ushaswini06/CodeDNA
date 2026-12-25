package com.codedna.backend.mistake;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "mistake_patterns")
public class MistakePattern {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "mistake_type_id", nullable = false)
    private Long mistakeTypeId;

    @Column(name = "topic_id")
    private Long topicId;

    @Column(name = "occurrence_count", nullable = false)
    private int occurrenceCount = 1;

    @Column(name = "distinct_questions_count", nullable = false)
    private int distinctQuestionsCount = 1;

    @Column(name = "consecutive_clean_attempts", nullable = false)
    private int consecutiveCleanAttempts = 0;

    @Column(name = "confidence_level", nullable = false, length = 20)
    private String confidenceLevel = "LOW";

    @Column(nullable = false, length = 30)
    private String status = "OBSERVED";

    @Column(name = "first_seen_at", nullable = false)
    private Instant firstSeenAt = Instant.now();

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt = Instant.now();

    public MistakePattern() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public Long getMistakeTypeId() {
        return mistakeTypeId;
    }

    public void setMistakeTypeId(Long mistakeTypeId) {
        this.mistakeTypeId = mistakeTypeId;
    }

    public Long getTopicId() {
        return topicId;
    }

    public void setTopicId(Long topicId) {
        this.topicId = topicId;
    }

    public int getOccurrenceCount() {
        return occurrenceCount;
    }

    public void setOccurrenceCount(int occurrenceCount) {
        this.occurrenceCount = occurrenceCount;
    }

    public int getDistinctQuestionsCount() {
        return distinctQuestionsCount;
    }

    public void setDistinctQuestionsCount(int distinctQuestionsCount) {
        this.distinctQuestionsCount = distinctQuestionsCount;
    }

    public int getConsecutiveCleanAttempts() {
        return consecutiveCleanAttempts;
    }

    public void setConsecutiveCleanAttempts(int consecutiveCleanAttempts) {
        this.consecutiveCleanAttempts = consecutiveCleanAttempts;
    }

    public String getConfidenceLevel() {
        return confidenceLevel;
    }

    public void setConfidenceLevel(String confidenceLevel) {
        this.confidenceLevel = confidenceLevel;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getFirstSeenAt() {
        return firstSeenAt;
    }

    public void setFirstSeenAt(Instant firstSeenAt) {
        this.firstSeenAt = firstSeenAt;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public void setLastSeenAt(Instant lastSeenAt) {
        this.lastSeenAt = lastSeenAt;
    }
}

