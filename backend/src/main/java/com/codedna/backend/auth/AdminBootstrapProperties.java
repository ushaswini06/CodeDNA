package com.codedna.backend.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Optional, disabled-by-default bootstrap configuration for provisioning an
 * initial ADMIN account exclusively from environment variables.
 */
@ConfigurationProperties(prefix = "codedna.admin")
public record AdminBootstrapProperties(
        boolean enabled,
        String username,
        String email,
        String password,
        String fullName
) {
}

