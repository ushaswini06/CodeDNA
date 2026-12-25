package com.codedna.backend.auth.dto;

import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.User;
import java.time.Instant;
import java.util.UUID;

/**
 * Safe public user representation. NEVER includes passwordHash.
 */
public record UserResponse(
        UUID id,
        String username,
        String email,
        String fullName,
        Role role,
        String targetLevel,
        String preferredLanguage,
        Instant createdAt,
        Instant updatedAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getTargetLevel(),
                user.getPreferredLanguage(),
                user.getCreatedAt(),
                user.getUpdatedAt());
    }
}

