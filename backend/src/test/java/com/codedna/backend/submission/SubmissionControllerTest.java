package com.codedna.backend.submission;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codedna.backend.auth.JwtService;
import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.auth.UserRepository;
import com.codedna.backend.common.RateLimitExceededException;
import com.codedna.backend.config.RestAccessDeniedHandler;
import com.codedna.backend.config.RestAuthenticationEntryPoint;
import com.codedna.backend.config.SecurityConfig;
import com.codedna.backend.submission.dto.RunCodeResponse;
import com.codedna.backend.submission.dto.SubmissionResponse;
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

@WebMvcTest(SubmissionController.class)
@Import({
        SecurityConfig.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
class SubmissionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SubmissionService submissionService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    private static UsernamePasswordAuthenticationToken userAuth() {
        UserPrincipal principal = new UserPrincipal(
                UUID.randomUUID(), "student@test.com", Role.USER);
        return new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    @Test
    void unauthenticatedRequestsReturn401() throws Exception {
        mockMvc.perform(post("/api/v1/submissions/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/submissions/" + UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void runCodeReturns200ForAuthenticatedUser() throws Exception {
        UUID questionId = UUID.randomUUID();
        when(submissionService.runCode(any(), any()))
                .thenReturn(new RunCodeResponse(
                        SubmissionStatus.ACCEPTED, 2, 2, 22, 15000, null, "All executed test cases passed.", List.of()));

        String body = """
                {
                  "questionId": "%s",
                  "language": "java",
                  "sourceCode": "class Solution {}"
                }
                """.formatted(questionId);

        mockMvc.perform(post("/api/v1/submissions/run")
                        .with(authentication(userAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.passedTests").value(2));
    }

    @Test
    void submitCodeReturns202Accepted() throws Exception {
        UUID questionId = UUID.randomUUID();
        UUID submissionId = UUID.randomUUID();
        when(submissionService.submitCode(any(), any()))
                .thenReturn(new SubmissionResponse(
                        submissionId, questionId, "python", SubmissionStatus.RUNNING,
                        0, 5, null, null, null, "Execution in progress...", 1500,
                        List.of(), Instant.now(), null));

        String body = """
                {
                  "questionId": "%s",
                  "language": "python",
                  "sourceCode": "print(1)"
                }
                """.formatted(questionId);

        mockMvc.perform(post("/api/v1/submissions")
                        .with(authentication(userAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("RUNNING"))
                .andExpect(jsonPath("$.pollAfterMs").value(1500));
    }

    @Test
    void rateLimitExceededReturns429() throws Exception {
        when(submissionService.runCode(any(), any()))
                .thenThrow(new RateLimitExceededException("Too many requests."));

        String body = """
                {
                  "questionId": "%s",
                  "language": "java",
                  "sourceCode": "class Solution {}"
                }
                """.formatted(UUID.randomUUID());

        mockMvc.perform(post("/api/v1/submissions/run")
                        .with(authentication(userAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }
}
