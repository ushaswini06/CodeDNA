package com.codedna.backend.submission.dto;

import com.codedna.backend.submission.SubmissionStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SubmissionResponse(
        UUID id,
        UUID questionId,
        String language,
        SubmissionStatus status,
        int passedTests,
        int totalTests,
        Integer runtimeMs,
        Integer memoryKb,
        String compileOutput,
        String message,
        Integer pollAfterMs,
        List<SampleTestResultResponse> sampleResults,
        Instant submittedAt,
        Instant completedAt
) {
}

