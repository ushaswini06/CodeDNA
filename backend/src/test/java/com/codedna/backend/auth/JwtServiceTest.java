package com.codedna.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String TEST_SECRET = "test-secret-key-for-unit-tests-only-minimum-32-bytes!";
    private static final String OTHER_SECRET = "different-secret-key-for-unit-tests-minimum-32-bytes!";

    private final SecretKey testKey =
            Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));

    private JwtService newService(long expirationMs) {
        return new JwtService(new JwtProperties(TEST_SECRET, expirationMs));
    }

    private User sampleUser() {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setUsername("dev_user");
        u.setEmail("dev@example.com");
        u.setRole(Role.USER);
        return u;
    }

    @Test
    void generatesAndValidatesTokenRoundTrip() {
        JwtService jwtService = newService(60_000);
        User user = sampleUser();

        String token = jwtService.generateToken(user);
        Optional<JwtClaims> parsed = jwtService.parseAndValidate(token);

        assertThat(parsed).isPresent();
        assertThat(parsed.get().userId()).isEqualTo(user.getId());
        assertThat(parsed.get().username()).isEqualTo("dev_user");
        assertThat(parsed.get().role()).isEqualTo(Role.USER);
    }

    @Test
    void rejectsExpiredToken() {
        JwtService jwtService = newService(60_000);
        Instant past = Instant.now().minusSeconds(120);

        String expired = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("username", "dev_user")
                .claim("role", "USER")
                .issuedAt(Date.from(past.minusSeconds(60)))
                .expiration(Date.from(past))
                .signWith(testKey, Jwts.SIG.HS256)
                .compact();

        assertThat(jwtService.parseAndValidate(expired)).isEmpty();
    }

    @Test
    void rejectsTamperedTokenAndWrongKey() {
        JwtService jwtService = newService(60_000);
        String valid = jwtService.generateToken(sampleUser());
        int sigStart = valid.lastIndexOf('.') + 1;
        // Deterministically flip a non-trailing signature character so the decoded byte always changes.
        int flipIdx = sigStart + 5;
        char original = valid.charAt(flipIdx);
        char replacement = (original == 'A') ? 'B' : 'A';
        String tampered = valid.substring(0, flipIdx) + replacement + valid.substring(flipIdx + 1);
        assertThat(jwtService.parseAndValidate(tampered)).isEmpty();

        SecretKey wrongKey = Keys.hmacShaKeyFor(OTHER_SECRET.getBytes(StandardCharsets.UTF_8));
        String wrongSig = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("username", "dev_user")
                .claim("role", "USER")
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(wrongKey, Jwts.SIG.HS256)
                .compact();
        assertThat(jwtService.parseAndValidate(wrongSig)).isEmpty();
    }

    @Test
    void rejectsTokenMissingRequiredClaimsOrInvalidValues() {
        JwtService jwtService = newService(60_000);
        Date now = Date.from(Instant.now());
        Date exp = Date.from(Instant.now().plusSeconds(60));

        String missingRole = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("username", "dev_user")
                .issuedAt(now).expiration(exp)
                .signWith(testKey, Jwts.SIG.HS256).compact();
        assertThat(jwtService.parseAndValidate(missingRole)).isEmpty();

        String missingUsername = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("role", "USER")
                .issuedAt(now).expiration(exp)
                .signWith(testKey, Jwts.SIG.HS256).compact();
        assertThat(jwtService.parseAndValidate(missingUsername)).isEmpty();

        String missingIssuedAt = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("username", "dev_user")
                .claim("role", "USER")
                .expiration(exp)
                .signWith(testKey, Jwts.SIG.HS256).compact();
        assertThat(jwtService.parseAndValidate(missingIssuedAt)).isEmpty();

        String nonUuidSub = Jwts.builder()
                .subject("not-a-uuid")
                .claim("username", "dev_user")
                .claim("role", "USER")
                .issuedAt(now).expiration(exp)
                .signWith(testKey, Jwts.SIG.HS256).compact();
        assertThat(jwtService.parseAndValidate(nonUuidSub)).isEmpty();

        String invalidRole = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("username", "dev_user")
                .claim("role", "SUPERADMIN")
                .issuedAt(now).expiration(exp)
                .signWith(testKey, Jwts.SIG.HS256).compact();
        assertThat(jwtService.parseAndValidate(invalidRole)).isEmpty();
    }

    @Test
    void failsFastWhenSecretMissingOrTooShort() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("", 60_000)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService(new JwtProperties("too-short", 60_000)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService(new JwtProperties(TEST_SECRET, 0)))
                .isInstanceOf(IllegalStateException.class);
    }
}

