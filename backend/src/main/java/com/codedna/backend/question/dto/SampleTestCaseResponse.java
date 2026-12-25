package com.codedna.backend.question.dto;

import com.codedna.backend.question.TestCase;
import java.util.UUID;

/**
 * Public sample test case returned to candidates (always is_hidden = false).
 */
public record SampleTestCaseResponse(
        UUID id,
        String inputData,
        String expectedOutput,
        int orderIndex
) {
    public static SampleTestCaseResponse from(TestCase tc) {
        return new SampleTestCaseResponse(
                tc.getId(), tc.getInputData(), tc.getExpectedOutput(), tc.getOrderIndex());
    }
}

