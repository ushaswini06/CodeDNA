package com.codedna.backend.submission.dto;

import com.codedna.backend.submission.SubmissionStatus;
import java.time.Instant;
import java.util.UUID;

public record SubmissionSummaryResponse(
        UUID id,
        String language,
        SubmissionStatus status,
        int passedTests,
        int totalTests,
        Integer runtimeMs,
        Integer memoryKb,
        Instant submittedAt,
        Instant completedAt
) {
}

