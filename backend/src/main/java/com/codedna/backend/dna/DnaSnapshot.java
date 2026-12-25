package com.codedna.backend.dna;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "dna_snapshots")
public class DnaSnapshot {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "submission_id", unique = true)
    private UUID submissionId;

    @Column(name = "overall_score")
    private Integer overallScore;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "dimensions_json", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> dimensionsJson = Map.of();

    @Column(name = "total_attempts_analyzed", nullable = false)
    private int totalAttemptsAnalyzed;

    @Column(name = "captured_at", nullable = false)
    private Instant capturedAt = Instant.now();

    public DnaSnapshot() {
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

    public UUID getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(UUID submissionId) {
        this.submissionId = submissionId;
    }

    public Integer getOverallScore() {
        return overallScore;
    }

    public void setOverallScore(Integer overallScore) {
        this.overallScore = overallScore;
    }

    public Map<String, Object> getDimensionsJson() {
        return dimensionsJson;
    }

    public void setDimensionsJson(Map<String, Object> dimensionsJson) {
        this.dimensionsJson = dimensionsJson != null ? dimensionsJson : Map.of();
    }

    public int getTotalAttemptsAnalyzed() {
        return totalAttemptsAnalyzed;
    }

    public void setTotalAttemptsAnalyzed(int totalAttemptsAnalyzed) {
        this.totalAttemptsAnalyzed = totalAttemptsAnalyzed;
    }

    public Instant getCapturedAt() {
        return capturedAt;
    }

    public void setCapturedAt(Instant capturedAt) {
        this.capturedAt = capturedAt;
    }
}

