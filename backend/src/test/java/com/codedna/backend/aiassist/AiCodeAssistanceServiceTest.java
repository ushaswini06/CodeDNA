package com.codedna.backend.aiassist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codedna.backend.aiassist.dto.AiAssistDtos.EvaluateSolutionRequest;
import com.codedna.backend.aiassist.dto.AiAssistDtos.EvaluateSolutionResponse;
import com.codedna.backend.aiassist.dto.AiAssistDtos.SimulateRunRequest;
import com.codedna.backend.aiassist.dto.AiAssistDtos.SimulateRunResponse;
import com.codedna.backend.aiclient.AiServiceClient;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiSimulateRunRequest;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiSimulateRunResponse;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiSimulateSampleResult;
import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.engine.SubmissionCompletedEvent;
import com.codedna.backend.engine.SubmissionOutboxRepository;
import com.codedna.backend.question.Question;
import com.codedna.backend.question.QuestionProgressService;
import com.codedna.backend.question.QuestionRepository;
import com.codedna.backend.question.QuestionService;
import com.codedna.backend.question.TestCase;
import com.codedna.backend.question.TestCaseRepository;
import com.codedna.backend.submission.ExecutionRateLimiter;
import com.codedna.backend.submission.Judge0Properties;
import com.codedna.backend.submission.Submission;
import com.codedna.backend.submission.SubmissionRepository;
import com.codedna.backend.submission.SubmissionStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class AiCodeAssistanceServiceTest {

    @Mock
    private AiServiceClient aiServiceClient;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private TestCaseRepository testCaseRepository;
    @Mock
    private QuestionService questionService;
    @Mock
    private SubmissionRepository submissionRepository;
    @Mock
    private QuestionProgressService questionProgressService;
    @Mock
    private SubmissionOutboxRepository outboxRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private AiCodeAssistanceService service;
    private UserPrincipal principal;
    private Question question;
    private TestCase sampleCase;

    @BeforeEach
    void setUp() {
        Judge0Properties props = new Judge0Properties(
                "http://localhost:2358", "", "", 5000, 15000, 65536, 10240, 10);
        ExecutionRateLimiter rateLimiter = new ExecutionRateLimiter(props);

        service = new AiCodeAssistanceService(
                aiServiceClient,
                questionRepository,
                testCaseRepository,
                questionService,
                submissionRepository,
                questionProgressService,
                outboxRepository,
                eventPublisher,
                rateLimiter,
                props);

        principal = new UserPrincipal(UUID.randomUUID(), "student@test.com", Role.USER);
        question = new Question();
        question.setId(UUID.randomUUID());
        question.setTitle("Two Sum");
        question.setDescription("Return indices of two numbers summing to target.");

        sampleCase = new TestCase();
        sampleCase.setId(UUID.randomUUID());
        sampleCase.setQuestionId(question.getId());
        sampleCase.setOrderIndex(1);
        sampleCase.setInputData("[2,7,11,15], 9");
        sampleCase.setExpectedOutput("[0, 1]");
        sampleCase.setHidden(false);
    }

    @Test
    void simulateRunUsesOnlyPublicSampleCasesAndSupportsC() {
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        when(questionService.canViewQuestion(question, principal)).thenReturn(true);
        when(testCaseRepository.findByQuestionIdAndHiddenFalseOrderByOrderIndexAsc(question.getId()))
                .thenReturn(List.of(sampleCase));
        when(aiServiceClient.simulateRun(any())).thenReturn(new FastApiSimulateRunResponse(
                true,
                "Gemini-generated simulated execution dry-run (not actual execution).",
                "ACCEPTED",
                1,
                1,
                "O(n)",
                "O(n)",
                null,
                "Dry-run finds 2 + 7 = 9.",
                List.of(),
                null,
                List.of(new FastApiSimulateSampleResult(1, "PASSED", "[2,7,11,15], 9", "[0, 1]", "[0, 1]", "Matched"))));

        SimulateRunResponse response = service.simulateRun(
                principal,
                new SimulateRunRequest(question.getId(), "c", "int main() { return 0; }", null));

        assertThat(response.simulated()).isTrue();
        assertThat(response.disclaimer()).containsIgnoringCase("simulated");
        assertThat(response.status()).isEqualTo(SubmissionStatus.ACCEPTED);
        assertThat(response.passedTests()).isEqualTo(1);

        ArgumentCaptor<FastApiSimulateRunRequest> captor = ArgumentCaptor.forClass(FastApiSimulateRunRequest.class);
        verify(aiServiceClient).simulateRun(captor.capture());
        assertThat(captor.getValue().language()).isEqualTo("c");
        assertThat(captor.getValue().sampleCases()).hasSize(1);
        verify(testCaseRepository, never()).findByQuestionIdOrderByOrderIndexAsc(any());
    }

    @Test
    void evaluateAndSubmitPersistsSubmissionRecordsProgressAndPublishesOutbox() {
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        when(questionService.canViewQuestion(question, principal)).thenReturn(true);
        when(testCaseRepository.findByQuestionIdAndHiddenFalseOrderByOrderIndexAsc(question.getId()))
                .thenReturn(List.of(sampleCase));
        when(outboxRepository.findBySubmissionId(any())).thenReturn(Optional.empty());
        when(aiServiceClient.simulateRun(any())).thenReturn(new FastApiSimulateRunResponse(
                true,
                "Gemini-generated simulated execution dry-run.",
                "WRONG_ANSWER",
                0,
                1,
                "O(n^2)",
                "O(1)",
                null,
                "Loop misses index 0.",
                List.of("Start inner loop at i + 1."),
                "Check bounds starting from 0.",
                List.of()));

        EvaluateSolutionResponse response = service.evaluateAndSubmit(
                principal,
                new EvaluateSolutionRequest(question.getId(), "cpp", "class Solution {};", null));

        assertThat(response.simulated()).isTrue();
        assertThat(response.status()).isEqualTo(SubmissionStatus.WRONG_ANSWER);
        assertThat(response.debuggingNotes()).containsExactly("Start inner loop at i + 1.");
        verify(submissionRepository).save(any(Submission.class));
        verify(questionProgressService).recordSubmissionOutcome(
                eq(principal.id()), eq(question.getId()), eq("WRONG_ANSWER"), eq(false));
        verify(outboxRepository).save(any());
        verify(eventPublisher).publishEvent(any(SubmissionCompletedEvent.class));
    }
}

