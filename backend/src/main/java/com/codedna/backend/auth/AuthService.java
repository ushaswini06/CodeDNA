package com.codedna.backend.auth;

import com.codedna.backend.auth.dto.AuthResponse;
import com.codedna.backend.auth.dto.LoginRequest;
import com.codedna.backend.auth.dto.RegisterRequest;
import com.codedna.backend.auth.dto.UpdateProfileRequest;
import com.codedna.backend.auth.dto.UserResponse;
import com.codedna.backend.common.DuplicateResourceException;
import com.codedna.backend.common.ResourceNotFoundException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Core authentication business logic for CodeDNA.
 * Enforces BCrypt hashing, strict USER role assignment on signup,
 * UTF-8 72-byte BCrypt guard on login, and generic login error messages.
 */
@Service
public class AuthService {

    private static final int BCRYPT_MAX_BYTES = 72;
    private static final String INVALID_CREDENTIALS_MSG = "Invalid email or password.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    // Pre-computed dummy BCrypt hash to equalize timing when an email does not exist.
    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        String normalizedUsername = request.username().trim();
        String normalizedFullName = request.fullName().trim();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }
        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new DuplicateResourceException("This username is already taken.");
        }

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(normalizedFullName);
        // Always assign USER on self-registration — never trust client input for privilege.
        user.setRole(Role.USER);

        User saved;
        try {
            saved = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateResourceException(
                    "An account with this email or username already exists.");
        }

        String token = jwtService.generateToken(saved);
        return AuthResponse.bearer(token, jwtService.getExpirationMs(), UserResponse.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        String rawPassword = request.password();

        // Guard against passwords exceeding BCrypt's 72-byte UTF-8 input limit.
        if (rawPassword == null
                || rawPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new BadCredentialsException(INVALID_CREDENTIALS_MSG);
        }

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null) {
            // Perform a dummy BCrypt check so response timing does not leak account existence.
            passwordEncoder.matches(rawPassword, dummyPasswordHash);
            throw new BadCredentialsException(INVALID_CREDENTIALS_MSG);
        }

        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new BadCredentialsException(INVALID_CREDENTIALS_MSG);
        }

        String token = jwtService.generateToken(user);
        return AuthResponse.bearer(token, jwtService.getExpirationMs(), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
        }
        if (request.targetLevel() != null && !request.targetLevel().isBlank()) {
            user.setTargetLevel(request.targetLevel().trim());
        }
        if (request.preferredLanguage() != null && !request.preferredLanguage().isBlank()) {
            user.setPreferredLanguage(request.preferredLanguage().trim().toLowerCase(Locale.ROOT));
        }

        User updated = userRepository.save(user);
        return UserResponse.from(updated);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}

