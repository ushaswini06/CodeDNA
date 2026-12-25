package com.codedna.backend.question.dto;

import com.codedna.backend.question.Difficulty;
import com.codedna.backend.question.ProgressStatus;
import com.codedna.backend.question.QuestionSource;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Candidate-safe question detail response.
 * Contains ONLY public sample test cases — hidden tests are never exposed here.
 */
public record QuestionDetailResponse(
        UUID id,
        String title,
        String slug,
        String description,
        Difficulty difficulty,
        int timeLimitMs,
        int memoryLimitKb,
        String constraintsText,
        List<Map<String, String>> examples,
        Map<String, String> starterCodes,
        QuestionSource source,
        List<TopicTagResponse> topics,
        List<SampleTestCaseResponse> sampleTestCases,
        ProgressStatus status,
        int attemptsCount,
        String lastVerdict,
        boolean bookmarked,
        Instant lastAttemptedAt,
        Instant solvedAt,
        Instant createdAt,
        Instant updatedAt
) {
}

