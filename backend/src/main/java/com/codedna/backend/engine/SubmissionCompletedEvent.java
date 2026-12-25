package com.codedna.backend.engine;

import java.util.UUID;

public record SubmissionCompletedEvent(UUID submissionId, UUID userId) {
}

