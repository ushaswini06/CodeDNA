package com.codedna.backend.aiassist.dto;

import com.codedna.backend.submission.SubmissionStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AiAssistDtos {

    private AiAssistDtos() {
    }

    public record SimulateRunRequest(
            @NotNull(message = "Question ID is required.") UUID questionId,
            @NotBlank(message = "Language is required.") String language,
            @NotBlank(message = "Source code is required.") String sourceCode,
            String customInput
    ) {
    }

    public record SimulateSampleResultDto(
            int testOrder,
            String status,
            String input,
            String expectedOutput,
            String simulatedOutput,
            String explanation
    ) {
    }

    public record SimulateRunResponse(
            boolean simulated,
            String disclaimer,
            SubmissionStatus status,
            int passedTests,
            int totalTests,
            String estimatedTimeComplexity,
            String estimatedSpaceComplexity,
            String compileOrSyntaxIssues,
            String explanation,
            List<String> debuggingNotes,
            String suggestedFix,
            List<SimulateSampleResultDto> sampleResults
    ) {
    }

    public record EvaluateSolutionRequest(
            @NotNull(message = "Question ID is required.") UUID questionId,
            @NotBlank(message = "Language is required.") String language,
            @NotBlank(message = "Source code is required.") String sourceCode,
            String approachNotes
    ) {
    }

    public record EvaluateSolutionResponse(
            UUID submissionId,
            UUID questionId,
            String language,
            boolean simulated,
            String disclaimer,
            SubmissionStatus status,
            int passedTests,
            int totalTests,
            String estimatedTimeComplexity,
            String estimatedSpaceComplexity,
            String compileOrSyntaxIssues,
            String explanation,
            List<String> debuggingNotes,
            String suggestedFix,
            List<SimulateSampleResultDto> sampleResults,
            Instant submittedAt,
            Instant completedAt
    ) {
    }
}

