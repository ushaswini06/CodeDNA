package com.codedna.backend.question;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codedna.backend.auth.JwtAuthenticationFilter;
import com.codedna.backend.auth.JwtClaims;
import com.codedna.backend.auth.JwtService;
import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.User;
import com.codedna.backend.auth.UserRepository;
import com.codedna.backend.common.GlobalExceptionHandler;
import com.codedna.backend.config.RestAccessDeniedHandler;
import com.codedna.backend.config.RestAuthenticationEntryPoint;
import com.codedna.backend.config.SecurityConfig;
import com.codedna.backend.question.dto.AdminTestCaseResponse;
import com.codedna.backend.question.dto.QuestionDetailResponse;
import com.codedna.backend.question.dto.TopicTagResponse;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminQuestionController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class AdminQuestionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QuestionService questionService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    private void mockJwt(String token, Role role) {
        UUID id = UUID.randomUUID();
        User u = new User();
        u.setId(id);
        u.setUsername(role == Role.ADMIN ? "admin1" : "student1");
        u.setRole(role);
        when(jwtService.parseAndValidate(token))
                .thenReturn(Optional.of(new JwtClaims(id, u.getUsername(), role)));
        when(userRepository.findById(id)).thenReturn(Optional.of(u));
    }

    private QuestionDetailResponse sampleDetail(UUID qId) {
        return new QuestionDetailResponse(
                qId, "New Question", "new-question", "Description", Difficulty.MEDIUM,
                2000, 262144, "1 <= n <= 100", List.of(), Map.of("java", "class Main {}"),
                QuestionSource.CURATED, List.of(new TopicTagResponse(1L, "Arrays", "arrays-hashing")),
                List.of(), ProgressStatus.UNSOLVED, 0, null, false, null, null,
                Instant.now(), Instant.now());
    }

    @Test
    void unauthenticatedRequestsReturn401() throws Exception {
        UUID qId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/admin/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/admin/questions/{id}/test-cases", qId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ordinaryUserCannotAccessAnyAdminEndpoint() throws Exception {
        mockJwt("user-jwt", Role.USER);
        UUID qId = UUID.randomUUID();

        String validBody = """
                {
                  "title": "New Question",
                  "slug": "new-question",
                  "description": "Problem statement",
                  "difficulty": "MEDIUM",
                  "topicSlugs": ["arrays-hashing"],
                  "testCases": [{"inputData": "1", "expectedOutput": "1", "hidden": false, "orderIndex": 1}]
                }
                """;

        mockMvc.perform(post("/api/v1/admin/questions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mockMvc.perform(put("/api/v1/admin/questions/{id}", qId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hack\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/admin/questions/{id}", qId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/questions/{id}/test-cases", qId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateUpdateDeleteAndViewHiddenTestCases() throws Exception {
        mockJwt("admin-jwt", Role.ADMIN);
        UUID qId = UUID.randomUUID();
        when(questionService.createQuestion(any(), any())).thenReturn(sampleDetail(qId));
        when(questionService.updateQuestion(any(), eq(qId), any())).thenReturn(sampleDetail(qId));
        when(questionService.getAllTestCasesForAdmin(qId)).thenReturn(List.of(
                new AdminTestCaseResponse(UUID.randomUUID(), qId, "1", "1", false, 1),
                new AdminTestCaseResponse(UUID.randomUUID(), qId, "99", "99", true, 2)));

        String validBody = """
                {
                  "title": "New Question",
                  "slug": "new-question",
                  "description": "Problem statement",
                  "difficulty": "MEDIUM",
                  "topicSlugs": ["arrays-hashing"],
                  "testCases": [{"inputData": "1", "expectedOutput": "1", "hidden": false, "orderIndex": 1}]
                }
                """;

        mockMvc.perform(post("/api/v1/admin/questions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("new-question"));

        mockMvc.perform(put("/api/v1/admin/questions/{id}", qId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Updated Title\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(qId.toString()));

        mockMvc.perform(get("/api/v1/admin/questions/{id}/test-cases", qId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].hidden").value(true));

        mockMvc.perform(delete("/api/v1/admin/questions/{id}", qId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-jwt"))
                .andExpect(status().isNoContent());
        verify(questionService).deleteQuestion(qId);
    }

    @Test
    void adminCreateRejectsInvalidPayloadWith400() throws Exception {
        mockJwt("admin-jwt", Role.ADMIN);

        mockMvc.perform(post("/api/v1/admin/questions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"slug\":\"BAD SLUG\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.details.title").exists())
                .andExpect(jsonPath("$.details.slug").exists());
    }
}

