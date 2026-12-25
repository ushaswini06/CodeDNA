package com.codedna.backend.mistake;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codedna.backend.aiclient.AiServiceClient;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiMistakeResponse;
import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.MistakeEventResponse;
import com.codedna.backend.question.Question;
import com.codedna.backend.question.QuestionRepository;
import com.codedna.backend.question.QuestionService;
import com.codedna.backend.question.TopicRepository;
import com.codedna.backend.submission.Submission;
import com.codedna.backend.submission.SubmissionRepository;
import com.codedna.backend.submission.SubmissionStatus;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class AiAnalysisIdempotencyTest {

    @Mock
    private AiServiceClient aiServiceClient;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private QuestionService questionService;
    @Mock
    private SubmissionRepository submissionRepository;
    @Mock
    private CodeReviewRepository codeReviewRepository;
    @Mock
    private MistakeTypeRepository mistakeTypeRepository;
    @Mock
    private MistakeEventRepository mistakeEventRepository;
    @Mock
    private MistakePatternRepository mistakePatternRepository;
    @Mock
    private MistakePatternQuestionRepository patternQuestionRepository;
    @Mock
    private MistakePatternCleanQuestionRepository cleanQuestionRepository;
    @Mock
    private MistakePatternTransitionRepository transitionRepository;
    @Mock
    private TopicRepository topicRepository;

    private AiAnalysisService service;
    private UserPrincipal principal;
    private Submission submission;
    private Question question;
    private MistakeType mistakeType;

    @BeforeEach
    void setUp() {
        service = new AiAnalysisService(
                aiServiceClient,
                questionRepository,
                questionService,
                submissionRepository,
                codeReviewRepository,
                mistakeTypeRepository,
                mistakeEventRepository,
                mistakePatternRepository,
                patternQuestionRepository,
                cleanQuestionRepository,
                transitionRepository,
                topicRepository);
        principal = new UserPrincipal(UUID.randomUUID(), "student@test.com", Role.USER);

        question = new Question();
        question.setId(UUID.randomUUID());
        question.setTitle("Two Sum");
        question.setDescription("Desc");
        question.setTopics(Set.of());
        question.setPublished(true);

        submission = new Submission();
        submission.setId(UUID.randomUUID());
        submission.setUserId(principal.id());
        submission.setQuestionId(question.getId());
        submission.setLanguage("java");
        submission.setSourceCode("class Solution {}");
        submission.setStatus(SubmissionStatus.WRONG_ANSWER);

        mistakeType = org.mockito.Mockito.mock(MistakeType.class);
        when(mistakeType.getId()).thenReturn(1L);
        when(mistakeType.getCode()).thenReturn("OFF_BY_ONE");
        when(mistakeType.getName()).thenReturn("Off-by-one");
    }

    @Test
    void concurrentDuplicateInsertDoesNotDoubleCountPattern() {
        MistakeEvent existing = new MistakeEvent();
        existing.setId(UUID.randomUUID());
        existing.setSubmissionId(submission.getId());
        existing.setQuestionId(question.getId());
        existing.setMistakeTypeId(1L);
        existing.setExplanation("Bound off by 1");
        existing.setEvidence("i < n - 1");
        existing.setConfidenceScore(BigDecimal.valueOf(0.9));
        existing.setRemediationTip("Use i < n");

        when(submissionRepository.findByIdAndUserId(submission.getId(), principal.id()))
                .thenReturn(Optional.of(submission));
        when(mistakeEventRepository.findBySubmissionIdAndUserId(submission.getId(), principal.id()))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(existing));
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        when(questionService.canViewQuestion(question, principal)).thenReturn(true);
        when(aiServiceClient.analyzeMistake(any())).thenReturn(
                new FastApiMistakeResponse("OFF_BY_ONE", "Off-by-one", "Bound off by 1", "i < n - 1", 0.9, "Use i < n", "Single"));
        when(mistakeTypeRepository.findByCode("OFF_BY_ONE")).thenReturn(Optional.of(mistakeType));
        when(mistakeTypeRepository.findById(1L)).thenReturn(Optional.of(mistakeType));
        when(mistakeEventRepository.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("uq_mistake_events_submission"));

        MistakeEventResponse resp = service.analyzeSubmissionMistake(principal, submission.getId());

        assertThat(resp.mistakeCode()).isEqualTo("OFF_BY_ONE");
        verify(mistakePatternRepository, never()).save(any());
        verify(transitionRepository, never()).save(any());
    }
}

