package com.codedna.backend.question;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import com.codedna.backend.question.dto.PageResponse;
import com.codedna.backend.question.dto.ProgressSummaryResponse;
import com.codedna.backend.question.dto.QuestionDetailResponse;
import com.codedna.backend.question.dto.QuestionSummaryResponse;
import com.codedna.backend.question.dto.SampleTestCaseResponse;
import com.codedna.backend.question.dto.TopicResponse;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({QuestionController.class, TopicController.class})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class QuestionAndTopicControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QuestionService questionService;

    @MockitoBean
    private QuestionProgressService progressService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    private UUID mockAuthenticatedUser(Role role) {
        UUID userId = UUID.randomUUID();
        User u = new User();
        u.setId(userId);
        u.setUsername("student1");
        u.setRole(role);
        when(jwtService.parseAndValidate("user-jwt"))
                .thenReturn(Optional.of(new JwtClaims(userId, "student1", role)));
        when(userRepository.findById(userId)).thenReturn(Optional.of(u));
        return userId;
    }

    @Test
    void unauthenticatedRequestsReturnJson401() throws Exception {
        mockMvc.perform(get("/api/v1/topics"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/questions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
    }

    @Test
    void authenticatedUserCanListTopicsAndFilterQuestions() throws Exception {
        mockAuthenticatedUser(Role.USER);

        when(questionService.listTopics(any()))
                .thenReturn(List.of(new TopicResponse(1L, "Arrays", "arrays-hashing", "Desc", 1, 2, 1)));

        mockMvc.perform(get("/api/v1/topics")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("arrays-hashing"))
                .andExpect(jsonPath("$[0].questionCount").value(2));

        UUID qId = UUID.randomUUID();
        QuestionSummaryResponse summary = new QuestionSummaryResponse(
                qId, "Two Sum", "two-sum", Difficulty.EASY, QuestionSource.CURATED, true,
                List.of(new TopicTagResponse(1L, "Arrays", "arrays-hashing")),
                ProgressStatus.UNSOLVED, 0, true, Instant.now());

        when(questionService.listQuestions(
                any(), eq(Difficulty.EASY), eq("arrays-hashing"), eq(ProgressStatus.UNSOLVED),
                eq(null), eq(true), eq("two"), eq(0), eq(20), eq("title,asc")))
                .thenReturn(new PageResponse<>(List.of(summary), 0, 20, 1, 1));

        mockMvc.perform(get("/api/v1/questions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt")
                        .param("difficulty", "EASY")
                        .param("topicSlug", "arrays-hashing")
                        .param("status", "UNSOLVED")
                        .param("bookmarked", "true")
                        .param("search", "two")
                        .param("sort", "title,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].slug").value("two-sum"))
                .andExpect(jsonPath("$.content[0].status").value("UNSOLVED"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void invalidPaginationOrSortReturns400BadRequest() throws Exception {
        mockAuthenticatedUser(Role.USER);
        when(questionService.listQuestions(any(), any(), any(), any(), any(), any(), any(), eq(0), eq(999), any()))
                .thenThrow(new IllegalArgumentException("Page size must be between 1 and 50."));

        mockMvc.perform(get("/api/v1/questions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt")
                        .param("size", "999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));
    }

    @Test
    void getQuestionBySlugReturnsSamplesWithoutHiddenFieldAndBookmarksWork() throws Exception {
        mockAuthenticatedUser(Role.USER);
        UUID qId = UUID.randomUUID();
        QuestionDetailResponse detail = new QuestionDetailResponse(
                qId, "Two Sum", "two-sum", "Desc", Difficulty.EASY, 2000, 262144,
                "n <= 10^5", List.of(), Map.of("java", "class Main {}"), QuestionSource.CURATED,
                List.of(new TopicTagResponse(1L, "Arrays", "arrays-hashing")),
                List.of(new SampleTestCaseResponse(UUID.randomUUID(), "4 9\n2 7 11 15", "0 1", 1)),
                ProgressStatus.UNSOLVED, 0, null, false, null, null, Instant.now(), Instant.now());

        when(questionService.getQuestionBySlug(any(), eq("two-sum"))).thenReturn(detail);

        mockMvc.perform(get("/api/v1/questions/two-sum")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sampleTestCases[0].expectedOutput").value("0 1"))
                .andExpect(jsonPath("$.sampleTestCases[0].hidden").doesNotExist());

        mockMvc.perform(post("/api/v1/questions/{id}/bookmark", qId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt"))
                .andExpect(status().isNoContent());
        verify(progressService).addBookmark(any(), eq(qId));

        mockMvc.perform(delete("/api/v1/questions/{id}/bookmark", qId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt"))
                .andExpect(status().isNoContent());
        verify(progressService).removeBookmark(any(), eq(qId));

        when(progressService.getProgressSummary(any()))
                .thenReturn(new ProgressSummaryResponse(
                        12, 2, 1, 9, 3,
                        new ProgressSummaryResponse.DifficultyCount(2, 6),
                        new ProgressSummaryResponse.DifficultyCount(0, 6),
                        new ProgressSummaryResponse.DifficultyCount(0, 0)));

        mockMvc.perform(get("/api/v1/questions/progress/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuestions").value(12))
                .andExpect(jsonPath("$.unsolved").value(9));
    }
}

