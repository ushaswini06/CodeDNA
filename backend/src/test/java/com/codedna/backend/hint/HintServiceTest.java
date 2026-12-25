package com.codedna.backend.hint;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codedna.backend.aiclient.AiServiceClient;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiHintResponse;
import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.hint.dto.HintDtos.HintResponse;
import com.codedna.backend.hint.dto.HintDtos.RequestHintPayload;
import com.codedna.backend.question.Question;
import com.codedna.backend.question.QuestionRepository;
import com.codedna.backend.question.QuestionService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class HintServiceTest {

    @Mock
    private AiHintRepository hintRepository;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private QuestionService questionService;
    @Mock
    private AiServiceClient aiServiceClient;

    private HintService hintService;
    private UserPrincipal principal;
    private Question question;

    @BeforeEach
    void setUp() {
        hintService = new HintService(hintRepository, questionRepository, questionService, aiServiceClient);
        principal = new UserPrincipal(UUID.randomUUID(), "student@test.com", Role.USER);
        question = new Question();
        question.setId(UUID.randomUUID());
        question.setTitle("Two Sum");
        question.setDescription("Find two numbers.");
        question.setPublished(true);
    }

    @Test
    void returnsCachedHintWithoutCallingAiService() {
        AiHint cached = new AiHint();
        cached.setId(UUID.randomUUID());
        cached.setUserId(principal.id());
        cached.setQuestionId(question.getId());
        cached.setHintLevel(1);
        cached.setTitle("Cached Title");
        cached.setHintText("Cached Hint");
        cached.setFocusArea("Hashing");
        cached.setNextStepQuestion("Next?");
        cached.setCreatedAt(Instant.now());

        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        when(questionService.canViewQuestion(question, principal)).thenReturn(true);
        when(hintRepository.findByUserIdAndQuestionIdAndHintLevel(principal.id(), question.getId(), 1))
                .thenReturn(Optional.of(cached));

        HintResponse resp = hintService.requestHint(
                principal, new RequestHintPayload(question.getId(), null, "java", "", 1));

        assertThat(resp.cached()).isTrue();
        assertThat(resp.title()).isEqualTo("Cached Title");
        verify(aiServiceClient, never()).generateHint(any());
    }

    @Test
    void generatesAndPersistsNewHintWhenNotCached() {
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        when(questionService.canViewQuestion(question, principal)).thenReturn(true);
        when(hintRepository.findByUserIdAndQuestionIdAndHintLevel(principal.id(), question.getId(), 1))
                .thenReturn(Optional.empty());
        when(hintRepository.findByUserIdAndQuestionIdOrderByHintLevelAsc(principal.id(), question.getId()))
                .thenReturn(List.of());
        when(aiServiceClient.generateHint(any()))
                .thenReturn(new FastApiHintResponse(1, "Use HashMap", "Track seen", "Hashing", "What key?"));

        HintResponse resp = hintService.requestHint(
                principal, new RequestHintPayload(question.getId(), null, "java", "class Solution {}", 1));

        assertThat(resp.cached()).isFalse();
        assertThat(resp.title()).isEqualTo("Use HashMap");
        verify(hintRepository).save(any(AiHint.class));
    }
}

