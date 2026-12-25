package com.codedna.backend.submission.dto;

public record SampleTestResultResponse(
        int testOrder,
        String status,
        String input,
        String expectedOutput,
        String actualOutput,
        String stderr,
        Integer runtimeMs,
        Integer memoryKb
) {
}

