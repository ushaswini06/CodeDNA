package com.codedna.backend.question.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record TestCaseRequest(
        @NotNull(message = "Test case input is required.")
        String inputData,

        @NotNull(message = "Expected output is required.")
        String expectedOutput,

        Boolean hidden,

        @Min(value = 0, message = "Order index must be non-negative.")
        Integer orderIndex
) {
}

