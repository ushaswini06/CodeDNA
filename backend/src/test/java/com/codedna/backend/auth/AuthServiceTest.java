package com.codedna.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codedna.backend.auth.dto.AuthResponse;
import com.codedna.backend.auth.dto.LoginRequest;
import com.codedna.backend.auth.dto.RegisterRequest;
import com.codedna.backend.auth.dto.UpdateProfileRequest;
import com.codedna.backend.auth.dto.UserResponse;
import com.codedna.backend.common.DuplicateResourceException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService(new JwtProperties(
                "unit-test-jwt-secret-key-at-least-32-bytes-long!!", 3_600_000));
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerHashesPasswordForcesUserRoleAndReturnsJwt() {
        when(userRepository.existsByEmailIgnoreCase("student@example.com")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("student01")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        AuthResponse response = authService.register(new RegisterRequest(
                " student01 ", "  STUDENT@Example.COM ", "StrongPass123!", " Student Name "));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getEmail()).isEqualTo("student@example.com");
        assertThat(saved.getUsername()).isEqualTo("student01");
        assertThat(saved.getFullName()).isEqualTo("Student Name");
        assertThat(saved.getRole()).isEqualTo(Role.USER);
        assertThat(saved.getPasswordHash()).isNotEqualTo("StrongPass123!");
        assertThat(passwordEncoder.matches("StrongPass123!", saved.getPasswordHash())).isTrue();

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.user().role()).isEqualTo(Role.USER);
        assertThat(jwtService.parseAndValidate(response.accessToken())).isPresent();
    }

    @Test
    void registerRejectsDuplicateEmailUsernameAndRaceCondition() {
        when(userRepository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("user1", "dup@example.com", "StrongPass123!", "User")))
                .isInstanceOf(DuplicateResourceException.class);

        when(userRepository.existsByEmailIgnoreCase("new@example.com")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("taken")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("taken", "new@example.com", "StrongPass123!", "User")))
                .isInstanceOf(DuplicateResourceException.class);

        when(userRepository.existsByUsernameIgnoreCase("racy")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("unique violation"));
        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("racy", "new@example.com", "StrongPass123!", "User")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void loginSucceedsAndReturnsGenericErrorForUnknownEmailOrWrongPassword() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername("alice");
        user.setEmail("alice@example.com");
        user.setRole(Role.USER);
        user.setPasswordHash(passwordEncoder.encode("CorrectPass1!"));

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(userRepository.findByEmailIgnoreCase("nobody@example.com")).thenReturn(Optional.empty());

        AuthResponse ok = authService.login(new LoginRequest("ALICE@example.com", "CorrectPass1!"));
        assertThat(ok.accessToken()).isNotBlank();
        assertThat(ok.user().username()).isEqualTo("alice");

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice@example.com", "WrongPass1!")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password.");

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@example.com", "WrongPass1!")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password.");
    }

    @Test
    void loginRejectsPasswordsExceeding72Utf8Bytes() {
        String over72 = "\uD83D\uDE80".repeat(20); // 80 UTF-8 bytes
        assertThatThrownBy(() -> authService.login(new LoginRequest("alice@example.com", over72)))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password.");
    }

    @Test
    void updateProfileChangesOnlyAllowedFields() {
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setId(id);
        user.setUsername("bob");
        user.setEmail("bob@example.com");
        user.setFullName("Bob Old");
        user.setRole(Role.USER);
        user.setTargetLevel("INTERN_NEW_GRAD");
        user.setPreferredLanguage("java");

        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse updated = authService.updateProfile(
                id, new UpdateProfileRequest("Bob New", "SDE1", "PYTHON"));

        assertThat(updated.fullName()).isEqualTo("Bob New");
        assertThat(updated.targetLevel()).isEqualTo("SDE1");
        assertThat(updated.preferredLanguage()).isEqualTo("python");
        assertThat(updated.role()).isEqualTo(Role.USER);
        assertThat(updated.email()).isEqualTo("bob@example.com");
    }
}

