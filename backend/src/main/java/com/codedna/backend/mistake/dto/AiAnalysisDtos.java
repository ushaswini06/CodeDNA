package com.codedna.backend.mistake.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AiAnalysisDtos {

    private AiAnalysisDtos() {
    }

    public record RequestCodeReviewPayload(
            @NotNull(message = "questionId is required.")
            UUID questionId,

            UUID submissionId,

            @NotBlank(message = "language is required.")
            @Size(max = 30)
            String language,

            @NotBlank(message = "sourceCode is required.")
            @Size(max = 65536)
            String sourceCode,

            @Size(max = 4000)
            String approachNotes
    ) {
    }

    public record CodeReviewResponse(
            UUID id,
            UUID questionId,
            UUID submissionId,
            String language,
            String correctnessAssessment,
            String timeComplexity,
            String spaceComplexity,
            int readabilityScore,
            List<String> strengths,
            List<String> edgeCaseGaps,
            List<String> improvementSuggestions,
            Instant createdAt
    ) {
    }

    public record MistakeEventResponse(
            UUID id,
            UUID submissionId,
            UUID questionId,
            String mistakeCode,
            String mistakeName,
            String explanation,
            String evidence,
            double confidenceScore,
            String remediationTip,
            String singleAttemptDisclaimer,
            Instant createdAt
    ) {
    }

    public record MistakePatternResponse(
            UUID id,
            String mistakeCode,
            String mistakeName,
            String topicSlug,
            String topicName,
            int occurrenceCount,
            int distinctQuestionsCount,
            int consecutiveCleanAttempts,
            String confidenceLevel,
            String status,
            Instant firstSeenAt,
            Instant lastSeenAt
    ) {
    }
}

