package com.codedna.backend.dna;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.codedna.backend.aiclient.AiServiceClient;
import com.codedna.backend.auth.UserRepository;
import com.codedna.backend.hint.AiHintRepository;
import com.codedna.backend.mistake.AiAnalysisService;
import com.codedna.backend.mistake.MistakeEventRepository;
import com.codedna.backend.mistake.MistakeTypeRepository;
import com.codedna.backend.question.QuestionProgressService;
import com.codedna.backend.question.QuestionService;
import com.codedna.backend.submission.Submission;
import com.codedna.backend.submission.SubmissionRepository;
import com.codedna.backend.submission.SubmissionStatus;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DnaServiceTest {

    @Mock
    private QuestionProgressService progressService;
    @Mock
    private QuestionService questionService;
    @Mock
    private AiAnalysisService aiAnalysisService;
    @Mock
    private AiServiceClient aiServiceClient;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SubmissionRepository submissionRepository;
    @Mock
    private MistakeEventRepository mistakeEventRepository;
    @Mock
    private MistakeTypeRepository mistakeTypeRepository;
    @Mock
    private AiHintRepository hintRepository;
    @Mock
    private DnaSnapshotRepository snapshotRepository;

    private DnaService dnaService;
    private UUID userId;

    @BeforeEach
    void setUp() {
        dnaService = new DnaService(
                progressService,
                questionService,
                aiAnalysisService,
                aiServiceClient,
                userRepository,
                submissionRepository,
                mistakeEventRepository,
                mistakeTypeRepository,
                hintRepository,
                snapshotRepository);
        userId = UUID.randomUUID();
    }

    @Test
    void pendingAiAnalysisForFailedSubmissionsKeepsConfidenceLow() {
        List<Submission> subs = List.of(
                submission(UUID.randomUUID(), SubmissionStatus.WRONG_ANSWER, 1, 5),
                submission(UUID.randomUUID(), SubmissionStatus.WRONG_ANSWER, 2, 5),
                submission(UUID.randomUUID(), SubmissionStatus.WRONG_ANSWER, 3, 5));

        when(submissionRepository.findByUserIdOrderBySubmittedAtAsc(userId)).thenReturn(subs);
        when(mistakeEventRepository.findByUserId(userId)).thenReturn(List.of());
        when(mistakeTypeRepository.findAll()).thenReturn(List.of());
        when(hintRepository.findByUserId(userId)).thenReturn(List.of());

        DnaService.ComputedDnaMetrics metrics = dnaService.computeDeterministicMetrics(userId);

        // Safeguard 1: missing AI analyses for all failures forces LOW confidence on AI-dependent metrics
        assertThat(metrics.dimensions().get("edgeCaseAwareness").confidence()).isEqualTo("LOW");
        assertThat(metrics.dimensions().get("timeComplexity").confidence()).isEqualTo("LOW");
        // Independently measurable metrics still compute MEDIUM confidence for 3 distinct questions
        assertThat(metrics.dimensions().get("debuggingConsistency").confidence()).isEqualTo("MEDIUM");
        assertThat(metrics.dimensions().get("hintIndependence").score()).isEqualTo(100);
        assertThat(metrics.dimensions().get("hintIndependence").confidence()).isEqualTo("MEDIUM");
    }

    @Test
    void fewerThanThreeQuestionsLeavesOverallScoreNull() {
        Submission s = submission(UUID.randomUUID(), SubmissionStatus.ACCEPTED, 5, 5);
        when(submissionRepository.findByUserIdOrderBySubmittedAtAsc(userId)).thenReturn(List.of(s));
        when(mistakeEventRepository.findByUserId(userId)).thenReturn(List.of());
        when(mistakeTypeRepository.findAll()).thenReturn(List.of());
        when(hintRepository.findByUserId(userId)).thenReturn(List.of());

        DnaService.ComputedDnaMetrics metrics = dnaService.computeDeterministicMetrics(userId);

        assertThat(metrics.overallScore()).isNull();
        assertThat(metrics.dimensions().get("hintIndependence").score()).isEqualTo(100);
        assertThat(metrics.dimensions().get("hintIndependence").confidence()).isEqualTo("LOW");
    }

    private Submission submission(UUID questionId, SubmissionStatus status, int passed, int total) {
        Submission s = new Submission();
        s.setId(UUID.randomUUID());
        s.setUserId(userId);
        s.setQuestionId(questionId);
        s.setStatus(status);
        s.setPassedTests(passed);
        s.setTotalTests(total);
        return s;
    }
}

