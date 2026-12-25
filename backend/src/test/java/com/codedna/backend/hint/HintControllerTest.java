package com.codedna.backend.hint;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codedna.backend.aiclient.AiServiceException;
import com.codedna.backend.auth.JwtService;
import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.auth.UserRepository;
import com.codedna.backend.config.RestAccessDeniedHandler;
import com.codedna.backend.config.RestAuthenticationEntryPoint;
import com.codedna.backend.config.SecurityConfig;
import com.codedna.backend.hint.dto.HintDtos.HintResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HintController.class)
@Import({
        SecurityConfig.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
class HintControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HintService hintService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    private static UsernamePasswordAuthenticationToken userAuth() {
        UserPrincipal principal = new UserPrincipal(UUID.randomUUID(), "student@test.com", Role.USER);
        return new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    @Test
    void unauthenticatedHintRequestReturns401() throws Exception {
        mockMvc.perform(post("/api/v1/ai/hints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedHintRequestReturns200() throws Exception {
        UUID qId = UUID.randomUUID();
        when(hintService.requestHint(any(), any()))
                .thenReturn(new HintResponse(
                        UUID.randomUUID(), qId, 1, "Think Hashing", "Use a map", "Hashing", "What key?", false, Instant.now()));

        mockMvc.perform(post("/api/v1/ai/hints")
                        .with(authentication(userAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"questionId":"%s","language":"java","currentCode":"","hintLevel":1}
                                """.formatted(qId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hintLevel").value(1))
                .andExpect(jsonPath("$.title").value("Think Hashing"));
    }

    @Test
    void aiUnavailableReturns503() throws Exception {
        UUID qId = UUID.randomUUID();
        when(hintService.requestHint(any(), any()))
                .thenThrow(new AiServiceException("AI service unavailable"));

        mockMvc.perform(post("/api/v1/ai/hints")
                        .with(authentication(userAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"questionId":"%s","language":"java","currentCode":"","hintLevel":1}
                                """.formatted(qId)))
                .andExpect(status().isServiceUnavailable());
    }
}

