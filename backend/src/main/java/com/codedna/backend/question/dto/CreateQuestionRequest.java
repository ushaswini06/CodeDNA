package com.codedna.backend.question.dto;

import com.codedna.backend.question.Difficulty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record CreateQuestionRequest(
        @NotBlank(message = "Title is required.")
        @Size(max = 200, message = "Title must be at most 200 characters.")
        String title,

        @NotBlank(message = "Slug is required.")
        @Size(max = 220, message = "Slug must be at most 220 characters.")
        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
                message = "Slug must be lowercase letters, numbers, and single hyphens.")
        String slug,

        @NotBlank(message = "Description is required.")
        String description,

        @NotNull(message = "Difficulty is required.")
        Difficulty difficulty,

        @Min(value = 100, message = "Time limit must be at least 100 ms.")
        @Max(value = 10000, message = "Time limit must be at most 10000 ms.")
        Integer timeLimitMs,

        @Min(value = 16384, message = "Memory limit must be at least 16384 KB.")
        @Max(value = 1048576, message = "Memory limit must be at most 1048576 KB.")
        Integer memoryLimitKb,

        String constraintsText,

        List<Map<String, String>> examples,

        Map<String, String> starterCodes,

        Boolean published,

        @NotEmpty(message = "At least one topic slug is required.")
        Set<String> topicSlugs,

        @Valid
        @NotEmpty(message = "At least one test case is required.")
        List<TestCaseRequest> testCases
) {
}

