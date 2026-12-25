package com.codedna.backend.health;

import java.time.Instant;

/**
 * Response payload for GET /api/v1/health.
 */
public record HealthResponse(
        String service,
        String status,
        String database,
        String message,
        Instant timestamp
) {
}

