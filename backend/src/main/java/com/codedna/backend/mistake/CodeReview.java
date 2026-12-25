package com.codedna.backend.mistake;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "code_reviews")
public class CodeReview {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "question_id", nullable = false)
    private UUID questionId;

    @Column(name = "submission_id")
    private UUID submissionId;

    @Column(nullable = false, length = 30)
    private String language;

    @Column(name = "correctness_assessment", nullable = false, columnDefinition = "TEXT")
    private String correctnessAssessment;

    @Column(name = "time_complexity", nullable = false, length = 120)
    private String timeComplexity;

    @Column(name = "space_complexity", nullable = false, length = 120)
    private String spaceComplexity;

    @Column(name = "readability_score", nullable = false)
    private int readabilityScore;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "strengths_json", nullable = false, columnDefinition = "jsonb")
    private List<String> strengths = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "edge_case_gaps_json", nullable = false, columnDefinition = "jsonb")
    private List<String> edgeCaseGaps = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "improvements_json", nullable = false, columnDefinition = "jsonb")
    private List<String> improvements = List.of();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public CodeReview() {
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

    public UUID getQuestionId() {
        return questionId;
    }

    public void setQuestionId(UUID questionId) {
        this.questionId = questionId;
    }

    public UUID getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(UUID submissionId) {
        this.submissionId = submissionId;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getCorrectnessAssessment() {
        return correctnessAssessment;
    }

    public void setCorrectnessAssessment(String correctnessAssessment) {
        this.correctnessAssessment = correctnessAssessment;
    }

    public String getTimeComplexity() {
        return timeComplexity;
    }

    public void setTimeComplexity(String timeComplexity) {
        this.timeComplexity = timeComplexity;
    }

    public String getSpaceComplexity() {
        return spaceComplexity;
    }

    public void setSpaceComplexity(String spaceComplexity) {
        this.spaceComplexity = spaceComplexity;
    }

    public int getReadabilityScore() {
        return readabilityScore;
    }

    public void setReadabilityScore(int readabilityScore) {
        this.readabilityScore = readabilityScore;
    }

    public List<String> getStrengths() {
        return strengths;
    }

    public void setStrengths(List<String> strengths) {
        this.strengths = strengths != null ? strengths : List.of();
    }

    public List<String> getEdgeCaseGaps() {
        return edgeCaseGaps;
    }

    public void setEdgeCaseGaps(List<String> edgeCaseGaps) {
        this.edgeCaseGaps = edgeCaseGaps != null ? edgeCaseGaps : List.of();
    }

    public List<String> getImprovements() {
        return improvements;
    }

    public void setImprovements(List<String> improvements) {
        this.improvements = improvements != null ? improvements : List.of();
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

