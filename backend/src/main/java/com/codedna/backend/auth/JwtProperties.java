package com.codedna.backend.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized JWT configuration bound from environment variables.
 * Never hardcode the signing secret in source code.
 */
@ConfigurationProperties(prefix = "codedna.jwt")
public record JwtProperties(
        String secret,
        long expirationMs
) {
}

