package com.codedna.backend.submission.dto;

import com.codedna.backend.submission.SubmissionStatus;
import java.util.List;

public record RunCodeResponse(
        SubmissionStatus status,
        int passedTests,
        int totalTests,
        Integer runtimeMs,
        Integer memoryKb,
        String compileOutput,
        String message,
        List<SampleTestResultResponse> sampleResults
) {
}

