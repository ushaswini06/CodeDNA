package com.codedna.backend.auth;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codedna.backend.auth.dto.AuthResponse;
import com.codedna.backend.auth.dto.UserResponse;
import com.codedna.backend.common.DuplicateResourceException;
import com.codedna.backend.common.GlobalExceptionHandler;
import com.codedna.backend.config.RestAccessDeniedHandler;
import com.codedna.backend.config.RestAuthenticationEntryPoint;
import com.codedna.backend.config.SecurityConfig;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    private User sampleUser(UUID id, Role role) {
        User u = new User();
        u.setId(id);
        u.setUsername("dev_user");
        u.setEmail("dev@example.com");
        u.setFullName("Dev User");
        u.setRole(role);
        u.setPasswordHash("$2a$10$hiddenhashshouldneverappear");
        u.setTargetLevel("INTERN_NEW_GRAD");
        u.setPreferredLanguage("java");
        u.setCreatedAt(Instant.now());
        u.setUpdatedAt(Instant.now());
        return u;
    }

    @Test
    void registerReturns201AndIgnoresInjectedAdminRole() throws Exception {
        UUID id = UUID.randomUUID();
        UserResponse userResp = UserResponse.from(sampleUser(id, Role.USER));
        when(authService.register(any()))
                .thenReturn(AuthResponse.bearer("jwt-token", 86_400_000, userResp));

        // Attacker attempts privilege escalation via "role": "ADMIN".
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "dev_user",
                                  "email": "dev@example.com",
                                  "password": "StrongPassword123!",
                                  "fullName": "Dev User",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("jwt-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void registerRejectsMultiBytePasswordExceeding72Utf8Bytes() throws Exception {
        String eightyByteEmojiPassword = "\uD83D\uDE80".repeat(20);
        String body = """
                {
                  "username": "dev_user",
                  "email": "dev@example.com",
                  "password": "%s",
                  "fullName": "Dev User"
                }
                """.formatted(eightyByteEmojiPassword);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.details.password").exists());
    }

    @Test
    void registerReturns409OnDuplicateAccount() throws Exception {
        when(authService.register(any()))
                .thenThrow(new DuplicateResourceException("An account with this email already exists."));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "dev_user",
                                  "email": "dev@example.com",
                                  "password": "StrongPassword123!",
                                  "fullName": "Dev User"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));
    }

    @Test
    void loginReturnsGeneric401OnBadCredentials() throws Exception {
        when(authService.login(any()))
                .thenThrow(new BadCredentialsException("Invalid email or password."));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "unknown@example.com",
                                  "password": "WrongPassword1!"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void meRequiresValidJwtAndRejectsDeletedUser() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        when(jwtService.parseAndValidate("bad-token")).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer bad-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        UUID deletedId = UUID.randomUUID();
        when(jwtService.parseAndValidate("deleted-user-token"))
                .thenReturn(Optional.of(new JwtClaims(deletedId, "ghost", Role.USER)));
        when(userRepository.findById(deletedId)).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer deleted-user-token"))
                .andExpect(status().isUnauthorized());

        UUID id = UUID.randomUUID();
        User dbUser = sampleUser(id, Role.USER);
        when(jwtService.parseAndValidate("valid-token"))
                .thenReturn(Optional.of(new JwtClaims(id, "dev_user", Role.USER)));
        when(userRepository.findById(id)).thenReturn(Optional.of(dbUser));
        when(authService.getCurrentUser(id)).thenReturn(UserResponse.from(dbUser));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("dev@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void patchMeUpdatesProfileAndLogoutDocumentsStatelessBehavior() throws Exception {
        UUID id = UUID.randomUUID();
        User dbUser = sampleUser(id, Role.USER);
        when(jwtService.parseAndValidate("valid-token"))
                .thenReturn(Optional.of(new JwtClaims(id, "dev_user", Role.USER)));
        when(userRepository.findById(id)).thenReturn(Optional.of(dbUser));
        when(authService.updateProfile(eq(id), any())).thenReturn(UserResponse.from(dbUser));

        mockMvc.perform(patch("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Updated Name",
                                  "preferredLanguage": "python",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"));

        mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", containsString("remain valid until expiration")));
    }
}

