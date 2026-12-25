package com.codedna.backend.mistake.dto;

import com.codedna.backend.question.dto.QuestionSummaryResponse;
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
            int cleanStreakTarget,
            String confidenceLevel,
            String status,
            Instant firstSeenAt,
            Instant lastSeenAt,
            List<QuestionSummaryResponse> recommendedQuestions
    ) {
    }

    public record MistakeHistoryItemResponse(
            UUID id,
            UUID submissionId,
            UUID questionId,
            String questionTitle,
            String questionSlug,
            String topicSlug,
            String topicName,
            String mistakeCode,
            String mistakeName,
            String explanation,
            String evidence,
            double confidenceScore,
            String remediationTip,
            Instant createdAt
    ) {
    }

    public record PatternTransitionResponse(
            UUID id,
            String fromStatus,
            String toStatus,
            String reason,
            UUID triggerSubmissionId,
            UUID triggerQuestionId,
            Instant createdAt
    ) {
    }
}
