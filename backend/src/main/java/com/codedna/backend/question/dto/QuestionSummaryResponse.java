package com.codedna.backend.question.dto;

import com.codedna.backend.question.Difficulty;
import com.codedna.backend.question.ProgressStatus;
import com.codedna.backend.question.QuestionSource;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record QuestionSummaryResponse(
        UUID id,
        String title,
        String slug,
        Difficulty difficulty,
        QuestionSource source,
        boolean published,
        List<TopicTagResponse> topics,
        ProgressStatus status,
        int attemptsCount,
        boolean bookmarked,
        Instant createdAt
) {
}

