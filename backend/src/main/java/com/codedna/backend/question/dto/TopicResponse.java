package com.codedna.backend.question.dto;

public record TopicResponse(
        Long id,
        String name,
        String slug,
        String description,
        int difficultyOrder,
        long questionCount,
        long solvedCount
) {
}

