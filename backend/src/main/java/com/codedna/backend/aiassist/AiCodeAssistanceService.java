package com.codedna.backend.aiassist;

import com.codedna.backend.aiassist.dto.AiAssistDtos.EvaluateSolutionRequest;
import com.codedna.backend.aiassist.dto.AiAssistDtos.EvaluateSolutionResponse;
import com.codedna.backend.aiassist.dto.AiAssistDtos.SimulateRunRequest;
import com.codedna.backend.aiassist.dto.AiAssistDtos.SimulateRunResponse;
import com.codedna.backend.aiassist.dto.AiAssistDtos.SimulateSampleResultDto;
import com.codedna.backend.aiclient.AiServiceClient;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiSimulateRunRequest;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiSimulateRunResponse;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiSimulateSampleCase;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiSimulateSampleResult;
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
import com.codedna.backend.submission.ExecutionRateLimiter;
import com.codedna.backend.submission.Judge0Language;
import com.codedna.backend.submission.Judge0Properties;
import com.codedna.backend.submission.Submission;
import com.codedna.backend.submission.SubmissionRepository;
import com.codedna.backend.submission.SubmissionStatus;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AiCodeAssistanceService {

    private static final String SIMULATION_DISCLAIMER =
            "Gemini-generated simulated execution dry-run (not actual compilation or runtime execution).";

    private final AiServiceClient aiServiceClient;
    private final QuestionRepository questionRepository;
    private final TestCaseRepository testCaseRepository;
    private final QuestionService questionService;
    private final SubmissionRepository submissionRepository;
    private final QuestionProgressService questionProgressService;
    private final SubmissionOutboxRepository outboxRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ExecutionRateLimiter rateLimiter;
    private final Judge0Properties limitsProperties;

    public AiCodeAssistanceService(
            AiServiceClient aiServiceClient,
            QuestionRepository questionRepository,
            TestCaseRepository testCaseRepository,
            QuestionService questionService,
            SubmissionRepository submissionRepository,
            QuestionProgressService questionProgressService,
            SubmissionOutboxRepository outboxRepository,
            ApplicationEventPublisher eventPublisher,
            ExecutionRateLimiter rateLimiter,
            Judge0Properties limitsProperties) {
        this.aiServiceClient = aiServiceClient;
        this.questionRepository = questionRepository;
        this.testCaseRepository = testCaseRepository;
        this.questionService = questionService;
        this.submissionRepository = submissionRepository;
        this.questionProgressService = questionProgressService;
        this.outboxRepository = outboxRepository;
        this.eventPublisher = eventPublisher;
        this.rateLimiter = rateLimiter;
        this.limitsProperties = limitsProperties;
    }

    @Transactional(readOnly = true)
    public SimulateRunResponse simulateRun(UserPrincipal principal, SimulateRunRequest request) {
        rateLimiter.checkAllowed(principal.id());
        validatePayloadSizes(request.sourceCode(), request.customInput());
        Judge0Language language = Judge0Language.fromKey(request.language());
        Question question = loadVisibleQuestion(request.questionId(), principal);

        List<FastApiSimulateSampleCase> sampleCases = loadPublicSampleCases(question.getId(), request.customInput());
        FastApiSimulateRunResponse ai = aiServiceClient.simulateRun(new FastApiSimulateRunRequest(
                question.getTitle(),
                question.getDescription(),
                language.getKey(),
                request.sourceCode(),
                sampleCases,
                request.customInput() != null && !request.customInput().isBlank() ? request.customInput() : null));

        SubmissionStatus status = mapStatus(ai.overallStatus());
        List<SimulateSampleResultDto> sampleResults = mapSampleResults(ai.sampleResults());
        int total = ai.totalTests() > 0 ? ai.totalTests() : sampleResults.size();
        int passed = Math.min(Math.max(ai.passedTests(), 0), total);

        return new SimulateRunResponse(
                true,
                ai.disclaimer() != null && !ai.disclaimer().isBlank() ? ai.disclaimer() : SIMULATION_DISCLAIMER,
                status,
                passed,
                total,
                ai.estimatedTimeComplexity(),
                ai.estimatedSpaceComplexity(),
                ai.compileOrSyntaxIssues(),
                ai.explanation(),
                ai.debuggingNotes() != null ? ai.debuggingNotes() : List.of(),
                ai.suggestedFix(),
                sampleResults);
    }

    @Transactional
    public EvaluateSolutionResponse evaluateAndSubmit(UserPrincipal principal, EvaluateSolutionRequest request) {
        rateLimiter.checkAllowed(principal.id());
        validatePayloadSizes(request.sourceCode(), null);
        Judge0Language language = Judge0Language.fromKey(request.language());
        Question question = loadVisibleQuestion(request.questionId(), principal);

        List<FastApiSimulateSampleCase> sampleCases = loadPublicSampleCases(question.getId(), null);
        FastApiSimulateRunResponse ai = aiServiceClient.simulateRun(new FastApiSimulateRunRequest(
                question.getTitle(),
                question.getDescription(),
                language.getKey(),
                request.sourceCode(),
                sampleCases,
                null));

        SubmissionStatus status = mapStatus(ai.overallStatus());
        List<SimulateSampleResultDto> sampleResults = mapSampleResults(ai.sampleResults());
        int total = Math.max(ai.totalTests(), Math.max(sampleResults.size(), 1));
        int passed = Math.min(Math.max(ai.passedTests(), 0), total);
        Instant now = Instant.now();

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
        submission.setStatus(status);
        submission.setPassedTests(passed);
        submission.setTotalTests(total);
        submission.setCompileOutput(ai.compileOrSyntaxIssues());
        submission.setSubmittedAt(now);
        submission.setCompletedAt(now);

        if (status.countsTowardProgress()) {
            questionProgressService.recordSubmissionOutcome(
                    principal.id(),
                    question.getId(),
                    status.name(),
                    status == SubmissionStatus.ACCEPTED);
            submission.setProgressRecorded(true);
        }

        submissionRepository.save(submission);

        if (status.countsTowardProgress() && outboxRepository.findBySubmissionId(submission.getId()).isEmpty()) {
            SubmissionOutboxEvent outbox = new SubmissionOutboxEvent();
            outbox.setId(UUID.randomUUID());
            outbox.setSubmissionId(submission.getId());
            outbox.setUserId(principal.id());
            outbox.setStatus("PENDING");
            outbox.setNextAttemptAt(now);
            outboxRepository.save(outbox);
            eventPublisher.publishEvent(new SubmissionCompletedEvent(submission.getId(), principal.id()));
        }

        return new EvaluateSolutionResponse(
                submission.getId(),
                question.getId(),
                language.getKey(),
                true,
                ai.disclaimer() != null && !ai.disclaimer().isBlank() ? ai.disclaimer() : SIMULATION_DISCLAIMER,
                status,
                passed,
                total,
                ai.estimatedTimeComplexity(),
                ai.estimatedSpaceComplexity(),
                ai.compileOrSyntaxIssues(),
                ai.explanation(),
                ai.debuggingNotes() != null ? ai.debuggingNotes() : List.of(),
                ai.suggestedFix(),
                sampleResults,
                submission.getSubmittedAt(),
                submission.getCompletedAt());
    }

    private List<FastApiSimulateSampleCase> loadPublicSampleCases(UUID questionId, String customInput) {
        if (customInput != null && !customInput.isBlank()) {
            return List.of();
        }
        // Strict hidden-test isolation: ONLY non-hidden sample test cases are ever sent to AI.
        List<TestCase> sampleCases = testCaseRepository
                .findByQuestionIdAndHiddenFalseOrderByOrderIndexAsc(questionId);
        return sampleCases.stream()
                .map(tc -> new FastApiSimulateSampleCase(
                        tc.getOrderIndex(),
                        tc.getInputData(),
                        tc.getExpectedOutput()))
                .toList();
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
        if (sourceCode.getBytes(StandardCharsets.UTF_8).length > limitsProperties.maxSourceBytes()) {
            throw new IllegalArgumentException(
                    "Source code exceeds maximum allowed size of " + limitsProperties.maxSourceBytes() + " bytes.");
        }
        if (customInput != null
                && customInput.getBytes(StandardCharsets.UTF_8).length > limitsProperties.maxCustomInputBytes()) {
            throw new IllegalArgumentException(
                    "Custom input exceeds maximum allowed size of "
                            + limitsProperties.maxCustomInputBytes() + " bytes.");
        }
    }

    private static List<SimulateSampleResultDto> mapSampleResults(List<FastApiSimulateSampleResult> results) {
        if (results == null) {
            return List.of();
        }
        return results.stream()
                .map(r -> new SimulateSampleResultDto(
                        r.testOrder(),
                        r.status(),
                        r.input(),
                        r.expectedOutput(),
                        r.simulatedOutput(),
                        r.explanation()))
                .toList();
    }

    private static SubmissionStatus mapStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return SubmissionStatus.WRONG_ANSWER;
        }
        return switch (raw.trim().toUpperCase()) {
            case "ACCEPTED" -> SubmissionStatus.ACCEPTED;
            case "COMPILATION_ERROR" -> SubmissionStatus.COMPILATION_ERROR;
            case "RUNTIME_ERROR" -> SubmissionStatus.RUNTIME_ERROR;
            case "TIME_LIMIT_EXCEEDED" -> SubmissionStatus.TIME_LIMIT_EXCEEDED;
            default -> SubmissionStatus.WRONG_ANSWER;
        };
    }
}

