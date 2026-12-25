package com.codedna.backend.aiclient.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public final class AiInternalDtos {

    private AiInternalDtos() {
    }

    public record FastApiHintRequest(
            @JsonProperty("question_title") String questionTitle,
            @JsonProperty("question_description") String questionDescription,
            String language,
            @JsonProperty("current_code") String currentCode,
            @JsonProperty("hint_level") int hintLevel,
            @JsonProperty("previous_hints") List<String> previousHints
    ) {
    }

    public record FastApiHintResponse(
            @JsonProperty("hint_level") int hintLevel,
            String title,
            String hint,
            @JsonProperty("focus_area") String focusArea,
            @JsonProperty("next_step_question") String nextStepQuestion
    ) {
    }

    public record FastApiCodeReviewRequest(
            @JsonProperty("question_title") String questionTitle,
            @JsonProperty("question_description") String questionDescription,
            String language,
            @JsonProperty("source_code") String sourceCode,
            String verdict,
            @JsonProperty("runtime_ms") Integer runtimeMs,
            @JsonProperty("memory_kb") Integer memoryKb,
            @JsonProperty("approach_notes") String approachNotes
    ) {
    }

    public record FastApiCodeReviewResponse(
            @JsonProperty("correctness_assessment") String correctnessAssessment,
            @JsonProperty("time_complexity") String timeComplexity,
            @JsonProperty("space_complexity") String spaceComplexity,
            @JsonProperty("readability_score") int readabilityScore,
            List<String> strengths,
            @JsonProperty("edge_case_gaps") List<String> edgeCaseGaps,
            @JsonProperty("improvement_suggestions") List<String> improvementSuggestions
    ) {
    }

    public record FastApiMistakeRequest(
            @JsonProperty("question_title") String questionTitle,
            @JsonProperty("question_description") String questionDescription,
            @JsonProperty("topic_slugs") List<String> topicSlugs,
            String language,
            @JsonProperty("source_code") String sourceCode,
            String verdict,
            @JsonProperty("compile_output") String compileOutput,
            String stderr,
            @JsonProperty("passed_tests") Integer passedTests,
            @JsonProperty("total_tests") Integer totalTests,
            @JsonProperty("approach_notes") String approachNotes
    ) {
    }

    public record FastApiMistakeResponse(
            @JsonProperty("mistake_code") String mistakeCode,
            @JsonProperty("mistake_name") String mistakeName,
            String explanation,
            String evidence,
            @JsonProperty("confidence_score") double confidenceScore,
            @JsonProperty("remediation_tip") String remediationTip,
            @JsonProperty("single_attempt_disclaimer") String singleAttemptDisclaimer
    ) {
    }

    public record FastApiTopicMasteryItem(
            @JsonProperty("topic_slug") String topicSlug,
            @JsonProperty("topic_name") String topicName,
            @JsonProperty("solved_count") int solvedCount,
            @JsonProperty("total_questions") int totalQuestions
    ) {
    }

    public record FastApiMistakePatternSummary(
            @JsonProperty("mistake_code") String mistakeCode,
            @JsonProperty("topic_slug") String topicSlug,
            @JsonProperty("occurrence_count") int occurrenceCount,
            @JsonProperty("distinct_questions_count") int distinctQuestionsCount,
            String status
    ) {
    }

    public record FastApiRecommendationRequest(
            @JsonProperty("target_level") String targetLevel,
            @JsonProperty("preferred_language") String preferredLanguage,
            @JsonProperty("topic_mastery") List<FastApiTopicMasteryItem> topicMastery,
            @JsonProperty("mistake_patterns") List<FastApiMistakePatternSummary> mistakePatterns
    ) {
    }

    public record FastApiRecommendationItem(
            @JsonProperty("topic_slug") String topicSlug,
            @JsonProperty("target_difficulty") String targetDifficulty,
            int priority,
            String reason,
            @JsonProperty("suggested_focus") String suggestedFocus
    ) {
    }

    public record FastApiRecommendationResponse(
            String summary,
            List<FastApiRecommendationItem> recommendations
    ) {
    }

    public record FastApiSimulateSampleCase(
            @JsonProperty("test_order") int testOrder,
            @JsonProperty("input_data") String inputData,
            @JsonProperty("expected_output") String expectedOutput
    ) {
    }

    public record FastApiSimulateRunRequest(
            @JsonProperty("question_title") String questionTitle,
            @JsonProperty("question_description") String questionDescription,
            String language,
            @JsonProperty("source_code") String sourceCode,
            @JsonProperty("sample_cases") List<FastApiSimulateSampleCase> sampleCases,
            @JsonProperty("custom_input") String customInput
    ) {
    }

    public record FastApiSimulateSampleResult(
            @JsonProperty("test_order") int testOrder,
            String status,
            String input,
            @JsonProperty("expected_output") String expectedOutput,
            @JsonProperty("simulated_output") String simulatedOutput,
            String explanation
    ) {
    }

    public record FastApiSimulateRunResponse(
            boolean simulated,
            String disclaimer,
            @JsonProperty("overall_status") String overallStatus,
            @JsonProperty("passed_tests") int passedTests,
            @JsonProperty("total_tests") int totalTests,
            @JsonProperty("estimated_time_complexity") String estimatedTimeComplexity,
            @JsonProperty("estimated_space_complexity") String estimatedSpaceComplexity,
            @JsonProperty("compile_or_syntax_issues") String compileOrSyntaxIssues,
            String explanation,
            @JsonProperty("debugging_notes") List<String> debuggingNotes,
            @JsonProperty("suggested_fix") String suggestedFix,
            @JsonProperty("sample_results") List<FastApiSimulateSampleResult> sampleResults
    ) {
    }
}

