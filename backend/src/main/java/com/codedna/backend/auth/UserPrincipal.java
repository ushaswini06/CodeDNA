package com.codedna.backend.auth;

import java.util.UUID;

/**
 * Authenticated principal stored inside SecurityContextHolder.
 * Built from the current database user record so stale JWT roles are never trusted.
 */
public record UserPrincipal(
        UUID id,
        String username,
        Role role
) {
}

