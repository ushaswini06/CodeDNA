package com.codedna.backend.auth;

import java.util.UUID;

/**
 * Verified claims extracted from a CodeDNA access JWT.
 */
public record JwtClaims(
        UUID userId,
        String username,
        Role role
) {
}

