package com.codedna.backend.hint.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class HintDtos {

    private HintDtos() {
    }

    public record RequestHintPayload(
            @NotNull(message = "questionId is required.")
            UUID questionId,

            UUID submissionId,

            @NotBlank(message = "language is required.")
            @Size(max = 30)
            String language,

            @Size(max = 65536)
            String currentCode,

            @Min(value = 1, message = "hintLevel must be between 1 and 3.")
            @Max(value = 3, message = "hintLevel must be between 1 and 3.")
            int hintLevel
    ) {
    }

    public record HintResponse(
            UUID id,
            UUID questionId,
            int hintLevel,
            String title,
            String hint,
            String focusArea,
            String nextStepQuestion,
            boolean cached,
            Instant createdAt
    ) {
    }
}

