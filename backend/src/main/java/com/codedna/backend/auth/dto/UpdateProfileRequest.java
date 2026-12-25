package com.codedna.backend.auth.dto;

import jakarta.validation.constraints.Size;

/**
 * Request body for PATCH /api/v1/auth/me.
 * Allows updating only safe profile preferences — never role, email, or passwordHash.
 */
public record UpdateProfileRequest(
        @Size(min = 1, max = 120, message = "Full name must be between 1 and 120 characters.")
        String fullName,

        @Size(min = 1, max = 30, message = "Target level must be between 1 and 30 characters.")
        String targetLevel,

        @Size(min = 1, max = 30, message = "Preferred language must be between 1 and 30 characters.")
        String preferredLanguage
) {
}

