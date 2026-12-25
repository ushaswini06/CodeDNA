package com.codedna.backend.submission;

import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.common.ResourceNotFoundException;
import com.codedna.backend.engine.SubmissionCompletedEvent;
import com.codedna.backend.engine.SubmissionOutboxEvent;
import com.codedna.backend.engine.SubmissionOutboxRepository;
import com.codedna.backend.question.Question;
import com.codedna.backend.question.QuestionProgressService;
import com.codedna.backend.question.QuestionRepository;
import com.codedna.backend.question.QuestionService;
import com.codedna.backend.question.TestCase;
import com.codedna.backend.question.TestCaseRepository;
import com.codedna.backend.question.dto.PageResponse;
import com.codedna.backend.submission.Judge0Service.Judge0SubmissionResult;
import com.codedna.backend.submission.dto.CreateSubmissionRequest;
import com.codedna.backend.submission.dto.RunCodeRequest;
import com.codedna.backend.submission.dto.RunCodeResponse;
import com.codedna.backend.submission.dto.SampleTestResultResponse;
import com.codedna.backend.submission.dto.SubmissionResponse;
import com.codedna.backend.submission.dto.SubmissionSummaryResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubmissionService {

    private static final int DEFAULT_POLL_AFTER_MS = 1500;
    private static final String EXECUTION_UNAVAILABLE_MSG =
            "Code execution service is temporarily unavailable or timed out. Please retry; this did not affect your progress.";

    private final SubmissionRepository submissionRepository;
    private final SubmissionTestResultRepository testResultRepository;
    private final QuestionRepository questionRepository;
    private final TestCaseRepository testCaseRepository;
    private final QuestionService questionService;
    private final QuestionProgressService questionProgressService;
    private final Judge0Service judge0Service;
    private final ExecutionRateLimiter rateLimiter;
    private final Judge0Properties judge0Properties;
    private final SubmissionOutboxRepository outboxRepository;
    private final ApplicationEventPublisher eventPublisher;

    public SubmissionService(
            SubmissionRepository submissionRepository,
            SubmissionTestResultRepository testResultRepository,
            QuestionRepository questionRepository,
            TestCaseRepository testCaseRepository,
            QuestionService questionService,
            QuestionProgressService questionProgressService,
            Judge0Service judge0Service,
            ExecutionRateLimiter rateLimiter,
            Judge0Properties judge0Properties,
            SubmissionOutboxRepository outboxRepository,
            ApplicationEventPublisher eventPublisher) {
        this.submissionRepository = submissionRepository;
        this.testResultRepository = testResultRepository;
        this.questionRepository = questionRepository;
        this.testCaseRepository = testCaseRepository;
        this.questionService = questionService;
        this.questionProgressService = questionProgressService;
        this.judge0Service = judge0Service;
        this.rateLimiter = rateLimiter;
        this.judge0Properties = judge0Properties;
        this.outboxRepository = outboxRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public RunCodeResponse runCode(UserPrincipal principal, RunCodeRequest request) {
        rateLimiter.checkAllowed(principal.id());
        validatePayloadSizes(request.sourceCode(), request.customInput());
        Judge0Language language = Judge0Language.fromKey(request.language());
        Question question = loadVisibleQuestion(request.questionId(), principal);

        if (request.customInput() != null && !request.customInput().isBlank()) {
            Judge0SubmissionResult result = judge0Service.submitSync(
                    language,
                    request.sourceCode(),
                    request.customInput(),
                    null,
                    question.getTimeLimitMs(),
                    question.getMemoryLimitKb());

            SampleTestResultResponse sampleResult = new SampleTestResultResponse(
                    1,
                    toTestStatus(result.status()),
                    request.customInput(),
                    null,
                    result.stdout(),
                    result.stderr(),
                    result.runtimeMs(),
                    result.memoryKb());

            return new RunCodeResponse(
                    result.status(),
                    result.status() == SubmissionStatus.ACCEPTED ? 1 : 0,
                    1,
                    result.runtimeMs(),
                    result.memoryKb(),
                    result.compileOutput(),
                    buildUserMessage(result.status()),
                    List.of(sampleResult));
        }

        // Candidate-safe query: ONLY public sample test cases are ever loaded for Run Code.
        List<TestCase> sampleCases = testCaseRepository
                .findByQuestionIdAndHiddenFalseOrderByOrderIndexAsc(question.getId());
        if (sampleCases.isEmpty()) {
            throw new IllegalArgumentException("No sample test cases are available for this question.");
        }

        List<SampleTestResultResponse> sampleResults = new ArrayList<>();
        int passed = 0;
        Integer maxRuntime = null;
        Integer maxMemory = null;
        String compileOutput = null;
        SubmissionStatus overall = SubmissionStatus.ACCEPTED;

        for (int i = 0; i < sampleCases.size(); i++) {
            TestCase tc = sampleCases.get(i);
            Judge0SubmissionResult result = judge0Service.submitSync(
                    language,
                    request.sourceCode(),
                    tc.getInputData(),
                    tc.getExpectedOutput(),
                    question.getTimeLimitMs(),
                    question.getMemoryLimitKb());

            if (result.status() == SubmissionStatus.ACCEPTED) {
                passed++;
            } else if (overall == SubmissionStatus.ACCEPTED) {
                overall = result.status();
            }

            maxRuntime = maxNullable(maxRuntime, result.runtimeMs());
            maxMemory = maxNullable(maxMemory, result.memoryKb());
            if (compileOutput == null && result.compileOutput() != null && !result.compileOutput().isBlank()) {
                compileOutput = result.compileOutput();
            }

            sampleResults.add(new SampleTestResultResponse(
                    i + 1,
                    toTestStatus(result.status()),
                    tc.getInputData(),
                    tc.getExpectedOutput(),
                    result.stdout(),
                    result.stderr(),
                    result.runtimeMs(),
                    result.memoryKb()));

            // Stop early on compilation error or execution unavailable to avoid redundant calls.
            if (result.status() == SubmissionStatus.COMPILATION_ERROR
                    || result.status() == SubmissionStatus.EXECUTION_UNAVAILABLE) {
                overall = result.status();
                break;
            }
        }

        return new RunCodeResponse(
                overall,
                passed,
                sampleCases.size(),
                maxRuntime,
                maxMemory,
                compileOutput,
                buildUserMessage(overall),
                sampleResults);
    }

    @Transactional
    public SubmissionResponse submitCode(UserPrincipal principal, CreateSubmissionRequest request) {
        rateLimiter.checkAllowed(principal.id());
        validatePayloadSizes(request.sourceCode(), null);
        Judge0Language language = Judge0Language.fromKey(request.language());
        Question question = loadVisibleQuestion(request.questionId(), principal);

        List<TestCase> allTestCases = testCaseRepository
                .findByQuestionIdOrderByOrderIndexAsc(question.getId());
        if (allTestCases.isEmpty()) {
            throw new IllegalArgumentException("No test cases configured for this question.");
        }

        Submission submission = new Submission();
        submission.setId(UUID.randomUUID());
        submission.setUserId(principal.id());
        submission.setQuestionId(question.getId());
        submission.setLanguage(language.getKey());
        submission.setSourceCode(request.sourceCode());
        submission.setApproachNotes(
                request.approachNotes() != null && !request.approachNotes().isBlank()
                        ? request.approachNotes().trim()
                        : null);
        submission.setStatus(SubmissionStatus.RUNNING);
        submission.setPassedTests(0);
        submission.setTotalTests(allTestCases.size());
        submission.setSubmittedAt(Instant.now());
        submissionRepository.save(submission);

        List<SubmissionTestResult> testResults = new ArrayList<>();
        boolean dispatchFailed = false;

        for (TestCase tc : allTestCases) {
            String token = judge0Service.submitAsync(
                    language,
                    request.sourceCode(),
                    tc.getInputData(),
                    tc.getExpectedOutput(),
                    question.getTimeLimitMs(),
                    question.getMemoryLimitKb());

            SubmissionTestResult tr = new SubmissionTestResult();
            tr.setId(UUID.randomUUID());
            tr.setSubmissionId(submission.getId());
            tr.setTestCaseId(tc.getId());
            tr.setHidden(tc.isHidden());
            tr.setOrderIndex(tc.getOrderIndex());
            if (token == null) {
                dispatchFailed = true;
                tr.setStatus("EXECUTION_UNAVAILABLE");
            } else {
                tr.setJudge0Token(token);
                tr.setStatus("RUNNING");
            }
            testResults.add(tr);
        }

        testResultRepository.saveAll(testResults);

        if (dispatchFailed) {
            submission.setStatus(SubmissionStatus.EXECUTION_UNAVAILABLE);
            submission.setCompletedAt(Instant.now());
            submissionRepository.save(submission);
        }

        return toSubmissionResponse(submission, testResults, allTestCases);
    }

    @Transactional
    public SubmissionResponse getSubmission(UserPrincipal principal, UUID submissionId) {
        Submission submission = submissionRepository.findByIdAndUserId(submissionId, principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("Submission not found."));

        List<SubmissionTestResult> results = testResultRepository
                .findBySubmissionIdOrderByOrderIndexAsc(submission.getId());

        if (!submission.getStatus().isTerminal()) {
            pollAndAggregate(submission, results, principal);
        }

        List<TestCase> sampleCases = testCaseRepository
                .findByQuestionIdAndHiddenFalseOrderByOrderIndexAsc(submission.getQuestionId());
        return toSubmissionResponse(submission, results, sampleCases);
    }

    @Transactional(readOnly = true)
    public PageResponse<SubmissionSummaryResponse> listSubmissionsForQuestion(
            UserPrincipal principal, UUID questionId, int page, int size) {
        loadVisibleQuestion(questionId, principal);
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));

        Page<Submission> resultPage = submissionRepository
                .findByUserIdAndQuestionIdOrderBySubmittedAtDesc(
                        principal.id(), questionId, PageRequest.of(safePage, safeSize));

        List<SubmissionSummaryResponse> items = resultPage.getContent().stream()
                .map(s -> new SubmissionSummaryResponse(
                        s.getId(),
                        s.getLanguage(),
                        s.getStatus(),
                        s.getPassedTests(),
                        s.getTotalTests(),
                        s.getRuntimeMs(),
                        s.getMemoryKb(),
                        s.getSubmittedAt(),
                        s.getCompletedAt()))
                .toList();

        return new PageResponse<>(
                items,
                resultPage.getNumber(),
                resultPage.getSize(),
                resultPage.getTotalElements(),
                resultPage.getTotalPages());
    }

    private void pollAndAggregate(
            Submission submission, List<SubmissionTestResult> results, UserPrincipal principal) {
        boolean stillRunning = false;
        boolean unavailable = false;
        int passed = 0;
        Integer maxRuntime = null;
        Integer maxMemory = null;
        String compileOutput = submission.getCompileOutput();
        SubmissionStatus firstFailure = null;

        for (SubmissionTestResult tr : results) {
            if ("PENDING".equals(tr.getStatus()) || "RUNNING".equals(tr.getStatus())) {
                Judge0SubmissionResult polled = judge0Service.fetchResult(tr.getJudge0Token());
                if (polled.status() == SubmissionStatus.RUNNING) {
                    stillRunning = true;
                } else {
                    tr.setStatus(toTestStatus(polled.status()));
                    // Never store or expose hidden test outputs/stderr beyond internal verdict
                    if (!tr.isHidden()) {
                        tr.setActualOutput(polled.stdout());
                        tr.setStderr(polled.stderr());
                    }
                    tr.setRuntimeMs(polled.runtimeMs());
                    tr.setMemoryKb(polled.memoryKb());
                    if (compileOutput == null && polled.compileOutput() != null && !polled.compileOutput().isBlank()) {
                        compileOutput = polled.compileOutput();
                    }
                }
            }

            if ("PASSED".equals(tr.getStatus())) {
                passed++;
            } else if ("EXECUTION_UNAVAILABLE".equals(tr.getStatus())) {
                unavailable = true;
            } else if (!"RUNNING".equals(tr.getStatus()) && !"PENDING".equals(tr.getStatus())) {
                if (firstFailure == null) {
                    firstFailure = fromTestStatus(tr.getStatus());
                }
            }

            maxRuntime = maxNullable(maxRuntime, tr.getRuntimeMs());
            maxMemory = maxNullable(maxMemory, tr.getMemoryKb());
        }

        testResultRepository.saveAll(results);

        submission.setPassedTests(passed);
        submission.setRuntimeMs(maxRuntime);
        submission.setMemoryKb(maxMemory);
        submission.setCompileOutput(compileOutput);

        if (unavailable) {
            submission.setStatus(SubmissionStatus.EXECUTION_UNAVAILABLE);
            submission.setCompletedAt(Instant.now());
        } else if (!stillRunning) {
            SubmissionStatus finalStatus = firstFailure != null
                    ? firstFailure
                    : SubmissionStatus.ACCEPTED;
            submission.setStatus(finalStatus);
            submission.setCompletedAt(Instant.now());

            if (finalStatus.countsTowardProgress() && !submission.isProgressRecorded()) {
                questionProgressService.recordSubmissionOutcome(
                        principal.id(),
                        submission.getQuestionId(),
                        finalStatus.name(),
                        finalStatus == SubmissionStatus.ACCEPTED);
                submission.setProgressRecorded(true);

                if (outboxRepository.findBySubmissionId(submission.getId()).isEmpty()) {
                    SubmissionOutboxEvent outbox = new SubmissionOutboxEvent();
                    outbox.setId(UUID.randomUUID());
                    outbox.setSubmissionId(submission.getId());
                    outbox.setUserId(principal.id());
                    outbox.setStatus("PENDING");
                    outbox.setNextAttemptAt(Instant.now());
                    outboxRepository.save(outbox);
                    eventPublisher.publishEvent(
                            new SubmissionCompletedEvent(submission.getId(), principal.id()));
                }
            }
        }

        submissionRepository.save(submission);
    }

    private Question loadVisibleQuestion(UUID questionId, UserPrincipal principal) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found."));
        if (!questionService.canViewQuestion(question, principal)) {
            throw new ResourceNotFoundException("Question not found.");
        }
        return question;
    }

    private void validatePayloadSizes(String sourceCode, String customInput) {
        if (sourceCode.getBytes(StandardCharsets.UTF_8).length > judge0Properties.maxSourceBytes()) {
            throw new IllegalArgumentException(
                    "Source code exceeds maximum allowed size of " + judge0Properties.maxSourceBytes() + " bytes.");
        }
        if (customInput != null
                && customInput.getBytes(StandardCharsets.UTF_8).length > judge0Properties.maxCustomInputBytes()) {
            throw new IllegalArgumentException(
                    "Custom input exceeds maximum allowed size of "
                            + judge0Properties.maxCustomInputBytes() + " bytes.");
        }
    }

    private SubmissionResponse toSubmissionResponse(
            Submission submission, List<SubmissionTestResult> results, List<TestCase> sampleCases) {
        Map<UUID, TestCase> sampleMap = new HashMap<>();
        for (TestCase tc : sampleCases) {
            if (!tc.isHidden()) {
                sampleMap.put(tc.getId(), tc);
            }
        }

        // Strict hidden-test isolation: ONLY non-hidden sample test cases are serialized.
        List<SampleTestResultResponse> sampleResponses = new ArrayList<>();
        int displayOrder = 1;
        for (SubmissionTestResult tr : results) {
            if (!tr.isHidden()) {
                TestCase tc = sampleMap.get(tr.getTestCaseId());
                sampleResponses.add(new SampleTestResultResponse(
                        displayOrder++,
                        tr.getStatus(),
                        tc != null ? tc.getInputData() : null,
                        tc != null ? tc.getExpectedOutput() : null,
                        tr.getActualOutput(),
                        tr.getStderr(),
                        tr.getRuntimeMs(),
                        tr.getMemoryKb()));
            }
        }

        Integer pollAfterMs = submission.getStatus().isTerminal() ? null : DEFAULT_POLL_AFTER_MS;

        return new SubmissionResponse(
                submission.getId(),
                submission.getQuestionId(),
                submission.getLanguage(),
                submission.getStatus(),
                submission.getPassedTests(),
                submission.getTotalTests(),
                submission.getRuntimeMs(),
                submission.getMemoryKb(),
                submission.getCompileOutput(),
                buildUserMessage(submission.getStatus()),
                pollAfterMs,
                sampleResponses,
                submission.getSubmittedAt(),
                submission.getCompletedAt());
    }

    private static String toTestStatus(SubmissionStatus status) {
        return switch (status) {
            case ACCEPTED -> "PASSED";
            case WRONG_ANSWER -> "FAILED";
            case TIME_LIMIT_EXCEEDED -> "TIME_LIMIT_EXCEEDED";
            case COMPILATION_ERROR -> "COMPILATION_ERROR";
            case RUNTIME_ERROR -> "RUNTIME_ERROR";
            case EXECUTION_UNAVAILABLE -> "EXECUTION_UNAVAILABLE";
            case PENDING -> "PENDING";
            case RUNNING -> "RUNNING";
        };
    }

    private static SubmissionStatus fromTestStatus(String testStatus) {
        return switch (testStatus) {
            case "PASSED" -> SubmissionStatus.ACCEPTED;
            case "TIME_LIMIT_EXCEEDED" -> SubmissionStatus.TIME_LIMIT_EXCEEDED;
            case "COMPILATION_ERROR" -> SubmissionStatus.COMPILATION_ERROR;
            case "RUNTIME_ERROR" -> SubmissionStatus.RUNTIME_ERROR;
            case "EXECUTION_UNAVAILABLE" -> SubmissionStatus.EXECUTION_UNAVAILABLE;
            default -> SubmissionStatus.WRONG_ANSWER;
        };
    }

    private static String buildUserMessage(SubmissionStatus status) {
        return switch (status) {
            case ACCEPTED -> "All executed test cases passed.";
            case WRONG_ANSWER -> "One or more test cases produced an incorrect output.";
            case TIME_LIMIT_EXCEEDED -> "Execution exceeded the question time limit.";
            case COMPILATION_ERROR -> "Compilation failed. Check the compiler output below.";
            case RUNTIME_ERROR -> "Runtime error occurred during execution.";
            case EXECUTION_UNAVAILABLE -> EXECUTION_UNAVAILABLE_MSG;
            case PENDING, RUNNING -> "Execution in progress...";
        };
    }

    private static Integer maxNullable(Integer current, Integer candidate) {
        if (candidate == null) return current;
        if (current == null) return candidate;
        return Math.max(current, candidate);
    }
}
