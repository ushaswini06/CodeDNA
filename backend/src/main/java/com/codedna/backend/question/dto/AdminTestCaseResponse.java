package com.codedna.backend.question.dto;

import com.codedna.backend.question.TestCase;
import java.util.UUID;

/**
 * Full test case DTO strictly for ADMIN endpoints.
 */
public record AdminTestCaseResponse(
        UUID id,
        UUID questionId,
        String inputData,
        String expectedOutput,
        boolean hidden,
        int orderIndex
) {
    public static AdminTestCaseResponse from(TestCase tc) {
        return new AdminTestCaseResponse(
                tc.getId(),
                tc.getQuestionId(),
                tc.getInputData(),
                tc.getExpectedOutput(),
                tc.isHidden(),
                tc.getOrderIndex());
    }
}

