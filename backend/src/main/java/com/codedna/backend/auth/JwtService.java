package com.codedna.backend.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/**
 * Generates and strictly validates HS256 JWT access tokens.
 * Never logs token values or signing secrets.
 */
@Service
public class JwtService {

    static final int MIN_SECRET_BYTES = 32;
    private static final String CLAIM_USERNAME = "username";
    private static final String CLAIM_ROLE = "role";

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(JwtProperties properties) {
        if (properties == null || properties.secret() == null || properties.secret().isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET environment variable must be configured.");
        }
        byte[] keyBytes = properties.secret().getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET must be at least " + MIN_SECRET_BYTES + " UTF-8 bytes for HS256.");
        }
        if (properties.expirationMs() <= 0) {
            throw new IllegalStateException("JWT expirationMs must be positive.");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = properties.expirationMs();
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(expirationMs);

        return Jwts.builder()
                .subject(user.getId().toString())
                .claim(CLAIM_USERNAME, user.getUsername())
                .claim(CLAIM_ROLE, user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Validates signature, expiration, issued-at, and all required claims.
     * Returns Optional.empty() for any invalid, expired, tampered, or incomplete token.
     */
    public Optional<JwtClaims> parseAndValidate(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            // Require issuedAt and expiration explicitly.
            Date issuedAt = claims.getIssuedAt();
            Date expiration = claims.getExpiration();
            if (issuedAt == null || expiration == null) {
                return Optional.empty();
            }

            // Require subject to be a valid UUID.
            String subject = claims.getSubject();
            if (subject == null || subject.isBlank()) {
                return Optional.empty();
            }
            UUID userId = UUID.fromString(subject);

            // Require non-blank username claim.
            String username = claims.get(CLAIM_USERNAME, String.class);
            if (username == null || username.isBlank()) {
                return Optional.empty();
            }

            // Require valid Role enum claim.
            String roleRaw = claims.get(CLAIM_ROLE, String.class);
            if (roleRaw == null || roleRaw.isBlank()) {
                return Optional.empty();
            }
            Role role = Role.valueOf(roleRaw);

            return Optional.of(new JwtClaims(userId, username, role));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public long getExpirationMs() {
        return expirationMs;
    }
}

