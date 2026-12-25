package com.codedna.backend.submission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.common.RateLimitExceededException;
import com.codedna.backend.common.ResourceNotFoundException;
import com.codedna.backend.engine.SubmissionOutboxRepository;
import com.codedna.backend.question.Question;
import com.codedna.backend.question.QuestionProgressService;
import com.codedna.backend.question.QuestionRepository;
import com.codedna.backend.question.QuestionService;
import com.codedna.backend.question.TestCase;
import com.codedna.backend.question.TestCaseRepository;
import com.codedna.backend.submission.Judge0Service.Judge0SubmissionResult;
import com.codedna.backend.submission.dto.CreateSubmissionRequest;
import com.codedna.backend.submission.dto.RunCodeRequest;
import com.codedna.backend.submission.dto.RunCodeResponse;
import com.codedna.backend.submission.dto.SubmissionResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class SubmissionServiceTest {

    @Mock
    private SubmissionRepository submissionRepository;
    @Mock
    private SubmissionTestResultRepository testResultRepository;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private TestCaseRepository testCaseRepository;
    @Mock
    private QuestionService questionService;
    @Mock
    private QuestionProgressService questionProgressService;
    @Mock
    private Judge0Service judge0Service;
    @Mock
    private SubmissionOutboxRepository outboxRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private SubmissionService submissionService;
    private UserPrincipal userPrincipal;
    private Question question;
    private TestCase sampleCase;
    private TestCase hiddenCase;

    @BeforeEach
    void setUp() {
        Judge0Properties props = new Judge0Properties(
                "http://judge0.test", "", "", 5000, 15000, 65536, 10240, 2);
        ExecutionRateLimiter rateLimiter = new ExecutionRateLimiter(
                props, Clock.fixed(Instant.parse("2026-12-25T10:00:00Z"), ZoneOffset.UTC));

        submissionService = new SubmissionService(
                submissionRepository,
                testResultRepository,
                questionRepository,
                testCaseRepository,
                questionService,
                questionProgressService,
                judge0Service,
                rateLimiter,
                props,
                outboxRepository,
                eventPublisher);

        userPrincipal = new UserPrincipal(UUID.randomUUID(), "student@test.com", Role.USER);

        question = new Question();
        question.setId(UUID.randomUUID());
        question.setTitle("Two Sum");
        question.setTimeLimitMs(2000);
        question.setMemoryLimitKb(262144);
        question.setPublished(true);

        sampleCase = new TestCase();
        sampleCase.setId(UUID.randomUUID());
        sampleCase.setQuestionId(question.getId());
        sampleCase.setInputData("[2,7,11,15]\n9");
        sampleCase.setExpectedOutput("[0,1]");
        sampleCase.setHidden(false);
        sampleCase.setOrderIndex(0);

        hiddenCase = new TestCase();
        hiddenCase.setId(UUID.randomUUID());
        hiddenCase.setQuestionId(question.getId());
        hiddenCase.setInputData("SECRET_HIDDEN_INPUT");
        hiddenCase.setExpectedOutput("SECRET_HIDDEN_OUTPUT");
        hiddenCase.setHidden(true);
        hiddenCase.setOrderIndex(1);
    }

    @Test
    void runCodeUsesOnlySampleTestCasesAndDoesNotRecordProgress() {
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        when(questionService.canViewQuestion(question, userPrincipal)).thenReturn(true);
        when(testCaseRepository.findByQuestionIdAndHiddenFalseOrderByOrderIndexAsc(question.getId()))
                .thenReturn(List.of(sampleCase));
        when(judge0Service.submitSync(any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new Judge0SubmissionResult(
                        SubmissionStatus.ACCEPTED, "[0,1]", null, null, 25, 16000, "t1"));

        RunCodeResponse response = submissionService.runCode(
                userPrincipal,
                new RunCodeRequest(question.getId(), "java", "class Solution {}", null));

        assertThat(response.status()).isEqualTo(SubmissionStatus.ACCEPTED);
        assertThat(response.totalTests()).isEqualTo(1);
        assertThat(response.sampleResults()).hasSize(1);
        verify(questionProgressService, never()).recordSubmissionOutcome(any(), any(), any(), anyBoolean());
    }

    @Test
    void submitAndPollHidesHiddenTestCasesAndRecordsProgress() {
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        when(questionService.canViewQuestion(question, userPrincipal)).thenReturn(true);
        when(testCaseRepository.findByQuestionIdOrderByOrderIndexAsc(question.getId()))
                .thenReturn(List.of(sampleCase, hiddenCase));
        when(judge0Service.submitAsync(any(), any(), eq(sampleCase.getInputData()), any(), anyInt(), anyInt()))
                .thenReturn("tok-sample");
        when(judge0Service.submitAsync(any(), any(), eq(hiddenCase.getInputData()), any(), anyInt(), anyInt()))
                .thenReturn("tok-hidden");

        SubmissionResponse initial = submissionService.submitCode(
                userPrincipal,
                new CreateSubmissionRequest(question.getId(), "python", "print(1)", "hash map"));

        assertThat(initial.status()).isEqualTo(SubmissionStatus.RUNNING);
        assertThat(initial.totalTests()).isEqualTo(2);
        assertThat(initial.sampleResults()).hasSize(1);

        Submission saved = new Submission();
        saved.setId(initial.id());
        saved.setUserId(userPrincipal.id());
        saved.setQuestionId(question.getId());
        saved.setLanguage("python");
        saved.setStatus(SubmissionStatus.RUNNING);
        saved.setTotalTests(2);

        SubmissionTestResult rSample = new SubmissionTestResult();
        rSample.setId(UUID.randomUUID());
        rSample.setSubmissionId(saved.getId());
        rSample.setTestCaseId(sampleCase.getId());
        rSample.setJudge0Token("tok-sample");
        rSample.setHidden(false);
        rSample.setStatus("RUNNING");

        SubmissionTestResult rHidden = new SubmissionTestResult();
        rHidden.setId(UUID.randomUUID());
        rHidden.setSubmissionId(saved.getId());
        rHidden.setTestCaseId(hiddenCase.getId());
        rHidden.setJudge0Token("tok-hidden");
        rHidden.setHidden(true);
        rHidden.setStatus("RUNNING");

        when(submissionRepository.findByIdAndUserId(saved.getId(), userPrincipal.id()))
                .thenReturn(Optional.of(saved));
        when(testResultRepository.findBySubmissionIdOrderByOrderIndexAsc(saved.getId()))
                .thenReturn(List.of(rSample, rHidden));
        when(testCaseRepository.findByQuestionIdAndHiddenFalseOrderByOrderIndexAsc(question.getId()))
                .thenReturn(List.of(sampleCase));

        when(judge0Service.fetchResult("tok-sample"))
                .thenReturn(new Judge0SubmissionResult(
                        SubmissionStatus.ACCEPTED, "[0,1]", null, null, 20, 12000, "tok-sample"));
        when(judge0Service.fetchResult("tok-hidden"))
                .thenReturn(new Judge0SubmissionResult(
                        SubmissionStatus.WRONG_ANSWER, "SECRET_WRONG", null, null, 30, 14000, "tok-hidden"));

        SubmissionResponse finalRes = submissionService.getSubmission(userPrincipal, saved.getId());

        assertThat(finalRes.status()).isEqualTo(SubmissionStatus.WRONG_ANSWER);
        assertThat(finalRes.passedTests()).isEqualTo(1);
        assertThat(finalRes.totalTests()).isEqualTo(2);
        // Strict hidden-test isolation: only the 1 sample test is returned
        assertThat(finalRes.sampleResults()).hasSize(1);
        assertThat(finalRes.sampleResults().get(0).input()).doesNotContain("SECRET_HIDDEN_INPUT");
        assertThat(rHidden.getActualOutput()).isNull();

        verify(questionProgressService).recordSubmissionOutcome(
                userPrincipal.id(), question.getId(), "WRONG_ANSWER", false);
    }

    @Test
    void executionUnavailableDoesNotRecordProgress() {
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        when(questionService.canViewQuestion(question, userPrincipal)).thenReturn(true);
        when(testCaseRepository.findByQuestionIdOrderByOrderIndexAsc(question.getId()))
                .thenReturn(List.of(sampleCase));
        when(judge0Service.submitAsync(any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(null);

        SubmissionResponse response = submissionService.submitCode(
                userPrincipal,
                new CreateSubmissionRequest(question.getId(), "java", "class Solution {}", null));

        assertThat(response.status()).isEqualTo(SubmissionStatus.EXECUTION_UNAVAILABLE);
        verify(questionProgressService, never()).recordSubmissionOutcome(any(), any(), any(), anyBoolean());
    }

    @Test
    void getSubmissionEnforcesOwnership() {
        UUID otherSubmissionId = UUID.randomUUID();
        when(submissionRepository.findByIdAndUserId(otherSubmissionId, userPrincipal.id()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> submissionService.getSubmission(userPrincipal, otherSubmissionId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void rateLimiterBlocksExcessiveExecutionRequests() {
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));
        when(questionService.canViewQuestion(question, userPrincipal)).thenReturn(true);
        when(testCaseRepository.findByQuestionIdAndHiddenFalseOrderByOrderIndexAsc(question.getId()))
                .thenReturn(List.of(sampleCase));
        when(judge0Service.submitSync(any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new Judge0SubmissionResult(
                        SubmissionStatus.ACCEPTED, "[0,1]", null, null, 10, 10000, "t"));

        RunCodeRequest req = new RunCodeRequest(question.getId(), "java", "class Solution {}", null);
        submissionService.runCode(userPrincipal, req);
        submissionService.runCode(userPrincipal, req);

        assertThatThrownBy(() -> submissionService.runCode(userPrincipal, req))
                .isInstanceOf(RateLimitExceededException.class);
    }
}
