package com.codedna.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AdminBootstrapRunnerTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
    }

    @Test
    void doesNothingWhenDisabledByDefault() {
        AdminBootstrapRunner runner = new AdminBootstrapRunner(
                new AdminBootstrapProperties(false, "", "", "", ""),
                userRepository,
                passwordEncoder);

        runner.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any());
        verify(userRepository, never()).existsByEmailIgnoreCase(any());
    }

    @Test
    void provisionsInitialAdminSafelyWhenEnabled() {
        AdminBootstrapRunner runner = new AdminBootstrapRunner(
                new AdminBootstrapProperties(
                        true, "admin_user", "Admin@CodeDNA.local", "AdminPass123!", "Site Admin"),
                userRepository,
                passwordEncoder);

        when(userRepository.existsByEmailIgnoreCase("admin@codedna.local")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("admin_user")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        runner.run(new DefaultApplicationArguments());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getEmail()).isEqualTo("admin@codedna.local");
        assertThat(saved.getUsername()).isEqualTo("admin_user");
        assertThat(saved.getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getPasswordHash()).isNotEqualTo("AdminPass123!");
        assertThat(passwordEncoder.matches("AdminPass123!", saved.getPasswordHash())).isTrue();
    }

    @Test
    void skipsIdempotentlyIfAdminEmailAlreadyExists() {
        AdminBootstrapRunner runner = new AdminBootstrapRunner(
                new AdminBootstrapProperties(
                        true, "admin_user", "admin@codedna.local", "AdminPass123!", "Site Admin"),
                userRepository,
                passwordEncoder);

        when(userRepository.existsByEmailIgnoreCase("admin@codedna.local")).thenReturn(true);

        runner.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any());
    }

    @Test
    void failsFastWhenEnabledWithMissingOrOver72BytePassword() {
        AdminBootstrapRunner missingProps = new AdminBootstrapRunner(
                new AdminBootstrapProperties(true, "", "admin@codedna.local", "", "Admin"),
                userRepository,
                passwordEncoder);
        assertThatThrownBy(() -> missingProps.run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class);

        String over72Utf8 = "\uD83D\uDE80".repeat(20);
        AdminBootstrapRunner tooLong = new AdminBootstrapRunner(
                new AdminBootstrapProperties(true, "admin", "admin@codedna.local", over72Utf8, "Admin"),
                userRepository,
                passwordEncoder);
        assertThatThrownBy(() -> tooLong.run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class);
    }
}

