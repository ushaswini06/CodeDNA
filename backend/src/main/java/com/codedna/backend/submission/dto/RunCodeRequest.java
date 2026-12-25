package com.codedna.backend.submission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record RunCodeRequest(
        @NotNull(message = "questionId is required.")
        UUID questionId,

        @NotBlank(message = "language is required.")
        @Size(max = 30, message = "language must not exceed 30 characters.")
        String language,

        @NotBlank(message = "sourceCode is required.")
        @Size(max = 65536, message = "sourceCode must not exceed 64 KB.")
        String sourceCode,

        @Size(max = 10240, message = "customInput must not exceed 10 KB.")
        String customInput
) {
}

