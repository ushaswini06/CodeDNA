package com.codedna.backend.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Secure, idempotent, disabled-by-default initial ADMIN provisioning runner.
 * Never logs passwords or credentials and never overwrites an existing account.
 * Public /api/v1/auth/register always forces Role.USER.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);
    private static final int MIN_PASSWORD_CHARS = 8;
    private static final int MAX_BCRYPT_BYTES = 72;

    private final AdminBootstrapProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapRunner(
            AdminBootstrapProperties properties,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            return;
        }

        if (isBlank(properties.email()) || isBlank(properties.username())
                || isBlank(properties.password())) {
            throw new IllegalStateException(
                    "CODEDNA_ADMIN_ENABLED=true requires CODEDNA_ADMIN_EMAIL, "
                            + "CODEDNA_ADMIN_USERNAME, and CODEDNA_ADMIN_PASSWORD.");
        }

        String rawPassword = properties.password();
        int byteLen = rawPassword.getBytes(StandardCharsets.UTF_8).length;
        if (rawPassword.length() < MIN_PASSWORD_CHARS || byteLen > MAX_BCRYPT_BYTES) {
            throw new IllegalStateException(
                    "CODEDNA_ADMIN_PASSWORD must be at least 8 characters and at most 72 UTF-8 bytes.");
        }

        String normalizedEmail = properties.email().trim().toLowerCase(Locale.ROOT);
        String normalizedUsername = properties.username().trim();
        String fullName = isBlank(properties.fullName())
                ? "CodeDNA Administrator"
                : properties.fullName().trim();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            log.info("Admin bootstrap skipped: account already exists for configured email.");
            return;
        }
        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new IllegalStateException(
                    "CODEDNA_ADMIN_USERNAME is already taken by another account.");
        }

        User admin = new User();
        admin.setUsername(normalizedUsername);
        admin.setEmail(normalizedEmail);
        admin.setPasswordHash(passwordEncoder.encode(rawPassword));
        admin.setFullName(fullName);
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);

        log.info("Initial ADMIN account provisioned via environment configuration.");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

