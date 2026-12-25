package com.codedna.backend.question.dto;

public record ProgressSummaryResponse(
        long totalQuestions,
        long solved,
        long attempted,
        long unsolved,
        long bookmarked,
        DifficultyCount easy,
        DifficultyCount medium,
        DifficultyCount hard
) {
    public record DifficultyCount(long solved, long total) {
    }
}

