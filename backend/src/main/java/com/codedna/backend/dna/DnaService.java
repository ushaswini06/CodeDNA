package com.codedna.backend.dna;

import com.codedna.backend.aiclient.AiServiceClient;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiMistakePatternSummary;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiRecommendationItem;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiRecommendationRequest;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiRecommendationResponse;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiTopicMasteryItem;
import com.codedna.backend.auth.User;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.auth.UserRepository;
import com.codedna.backend.common.ResourceNotFoundException;
import com.codedna.backend.hint.AiHint;
import com.codedna.backend.hint.AiHintRepository;
import com.codedna.backend.mistake.AiAnalysisService;
import com.codedna.backend.mistake.MistakeEvent;
import com.codedna.backend.mistake.MistakeEventRepository;
import com.codedna.backend.mistake.MistakeType;
import com.codedna.backend.mistake.MistakeTypeRepository;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.MistakePatternResponse;
import com.codedna.backend.question.QuestionProgressService;
import com.codedna.backend.question.QuestionService;
import com.codedna.backend.question.dto.ProgressSummaryResponse;
import com.codedna.backend.question.dto.TopicResponse;
import com.codedna.backend.submission.Submission;
import com.codedna.backend.submission.SubmissionRepository;
import com.codedna.backend.submission.SubmissionStatus;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DnaService {

    private static final Set<String> EDGE_MISTAKE_CODES = Set.of(
            "EDGE_CASE_EMPTY", "OFF_BY_ONE", "NULL_OR_BOUNDS_ERROR");

    private final QuestionProgressService progressService;
    private final QuestionService questionService;
    private final AiAnalysisService aiAnalysisService;
    private final AiServiceClient aiServiceClient;
    private final UserRepository userRepository;
    private final SubmissionRepository submissionRepository;
    private final MistakeEventRepository mistakeEventRepository;
    private final MistakeTypeRepository mistakeTypeRepository;
    private final AiHintRepository hintRepository;
    private final DnaSnapshotRepository snapshotRepository;

    public DnaService(
            QuestionProgressService progressService,
            QuestionService questionService,
            AiAnalysisService aiAnalysisService,
            AiServiceClient aiServiceClient,
            UserRepository userRepository,
            SubmissionRepository submissionRepository,
            MistakeEventRepository mistakeEventRepository,
            MistakeTypeRepository mistakeTypeRepository,
            AiHintRepository hintRepository,
            DnaSnapshotRepository snapshotRepository) {
        this.progressService = progressService;
        this.questionService = questionService;
        this.aiAnalysisService = aiAnalysisService;
        this.aiServiceClient = aiServiceClient;
        this.userRepository = userRepository;
        this.submissionRepository = submissionRepository;
        this.mistakeEventRepository = mistakeEventRepository;
        this.mistakeTypeRepository = mistakeTypeRepository;
        this.hintRepository = hintRepository;
        this.snapshotRepository = snapshotRepository;
    }

    @Transactional(readOnly = true)
    public DnaProfileResponse getDnaProfile(UserPrincipal principal) {
        ProgressSummaryResponse summary = progressService.getProgressSummary(principal);
        List<TopicResponse> topics = questionService.listTopics(principal);
        List<MistakePatternResponse> patterns = aiAnalysisService.listPatterns(principal);
        ComputedDnaMetrics metrics = computeDeterministicMetrics(principal.id());

        long totalQuestions = summary.totalQuestions();
        int overallCompletion = totalQuestions > 0
                ? (int) Math.round((summary.solved() * 100.0) / totalQuestions)
                : 0;

        List<MistakePatternResponse> confirmed = patterns.stream()
                .filter(p -> "CONFIRMED_PATTERN".equals(p.status()))
                .toList();
        List<MistakePatternResponse> emerging = patterns.stream()
                .filter(p -> !"CONFIRMED_PATTERN".equals(p.status()))
                .toList();

        return new DnaProfileResponse(
                metrics.overallScore(),
                metrics.totalSubmissionsAnalyzed(),
                overallCompletion,
                summary.solved(),
                summary.attempted(),
                totalQuestions,
                "DNA scores are computed deterministically from "
                        + metrics.totalSubmissionsAnalyzed()
                        + " completed submissions across "
                        + metrics.distinctQuestionsAttempted()
                        + " questions.",
                metrics.dimensions(),
                topics,
                confirmed,
                emerging);
    }

    @Transactional
    public void upsertSnapshotForSubmission(UUID userId, UUID submissionId) {
        ComputedDnaMetrics metrics = computeDeterministicMetrics(userId);
        DnaSnapshot snapshot = snapshotRepository.findBySubmissionId(submissionId)
                .orElseGet(() -> {
                    DnaSnapshot created = new DnaSnapshot();
                    created.setId(UUID.randomUUID());
                    created.setUserId(userId);
                    created.setSubmissionId(submissionId);
                    return created;
                });

        Map<String, Object> dimsMap = new LinkedHashMap<>();
        metrics.dimensions().forEach((k, v) -> dimsMap.put(k, Map.of(
                "score", v.score() != null ? v.score() : -1,
                "confidence", v.confidence(),
                "sampleSize", v.sampleSize())));

        snapshot.setOverallScore(metrics.overallScore());
        snapshot.setDimensionsJson(dimsMap);
        snapshot.setTotalAttemptsAnalyzed(metrics.totalSubmissionsAnalyzed());
        snapshot.setCapturedAt(Instant.now());
        snapshotRepository.save(snapshot);
    }

    @Transactional(readOnly = true)
    public List<DnaSnapshotResponse> getHistory(UserPrincipal principal, String range) {
        List<DnaSnapshot> snapshots;
        if ("30d".equalsIgnoreCase(range)) {
            snapshots = snapshotRepository.findByUserIdAndCapturedAtAfterOrderByCapturedAtAsc(
                    principal.id(), Instant.now().minus(30, ChronoUnit.DAYS));
        } else if ("90d".equalsIgnoreCase(range)) {
            snapshots = snapshotRepository.findByUserIdAndCapturedAtAfterOrderByCapturedAtAsc(
                    principal.id(), Instant.now().minus(90, ChronoUnit.DAYS));
        } else {
            snapshots = snapshotRepository.findByUserIdOrderByCapturedAtAsc(principal.id());
        }

        return snapshots.stream()
                .map(s -> new DnaSnapshotResponse(
                        s.getId(),
                        s.getSubmissionId(),
                        s.getOverallScore(),
                        s.getTotalAttemptsAnalyzed(),
                        s.getDimensionsJson(),
                        s.getCapturedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public RecommendationResult getRecommendations(UserPrincipal principal) {
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        List<TopicResponse> topics = questionService.listTopics(principal);
        List<MistakePatternResponse> patterns = aiAnalysisService.listPatterns(principal);

        List<FastApiTopicMasteryItem> masteryItems = topics.stream()
                .map(t -> new FastApiTopicMasteryItem(
                        t.slug(),
                        t.name(),
                        (int) t.solvedCount(),
                        (int) t.questionCount()))
                .toList();

        List<FastApiMistakePatternSummary> patternItems = patterns.stream()
                .map(p -> new FastApiMistakePatternSummary(
                        p.mistakeCode(),
                        p.topicSlug(),
                        p.occurrenceCount(),
                        p.distinctQuestionsCount(),
                        p.status()))
                .toList();

        FastApiRecommendationResponse aiResp = aiServiceClient.recommendPractice(
                new FastApiRecommendationRequest(
                        user.getTargetLevel() != null ? user.getTargetLevel() : "INTERN_NEW_GRAD",
                        user.getPreferredLanguage() != null ? user.getPreferredLanguage() : "java",
                        masteryItems,
                        patternItems));

        return new RecommendationResult(aiResp.summary(), aiResp.recommendations());
    }

    ComputedDnaMetrics computeDeterministicMetrics(UUID userId) {
        List<Submission> completed = submissionRepository.findByUserIdOrderBySubmittedAtAsc(userId).stream()
                .filter(s -> s.getStatus().countsTowardProgress())
                .toList();

        int n = completed.size();
        Set<UUID> attemptedQuestions = new HashSet<>();
        Set<UUID> solvedQuestions = new HashSet<>();
        Map<UUID, Integer> attemptsPerQuestion = new HashMap<>();
        double passRatioSum = 0.0;
        int tleCount = 0;
        int acceptedSubmissionCount = 0;
        int failedSubmissionCount = 0;

        for (Submission s : completed) {
            attemptedQuestions.add(s.getQuestionId());
            attemptsPerQuestion.merge(s.getQuestionId(), 1, Integer::sum);

            int totalTests = Math.max(1, s.getTotalTests());
            passRatioSum += Math.min(1.0, (double) s.getPassedTests() / totalTests);

            if (s.getStatus() == SubmissionStatus.ACCEPTED) {
                solvedQuestions.add(s.getQuestionId());
                acceptedSubmissionCount++;
            } else {
                failedSubmissionCount++;
                if (s.getStatus() == SubmissionStatus.TIME_LIMIT_EXCEEDED) {
                    tleCount++;
                }
            }
        }

        List<MistakeEvent> mistakeEvents = mistakeEventRepository.findByUserId(userId);
        Map<Long, MistakeType> typesById = mistakeTypeRepository.findAll().stream()
                .collect(Collectors.toMap(MistakeType::getId, Function.identity()));

        Set<UUID> analyzedFailedSubmissions = new HashSet<>();
        int edgeMistakes = 0;
        int suboptimalMistakes = 0;

        for (MistakeEvent event : mistakeEvents) {
            analyzedFailedSubmissions.add(event.getSubmissionId());
            MistakeType mt = typesById.get(event.getMistakeTypeId());
            if (mt == null) continue;
            if (EDGE_MISTAKE_CODES.contains(mt.getCode())) {
                edgeMistakes++;
            }
            if ("TIME_COMPLEXITY_SUBOPTIMAL".equals(mt.getCode())) {
                suboptimalMistakes++;
            }
        }

        // Safeguard 1: Never treat pending/failed Gemini analyses as "0 mistakes".
        int aiAnalyzedDenominator = acceptedSubmissionCount + analyzedFailedSubmissions.size();
        boolean missingAiForAllFailures = failedSubmissionCount > 0 && analyzedFailedSubmissions.isEmpty();

        // 1. edgeCaseAwareness
        DimensionScore edgeDim;
        if (n == 0) {
            edgeDim = new DimensionScore(null, "LOW", 0);
        } else {
            double avgPassRatio = passRatioSum / n;
            double scoreVal;
            if (aiAnalyzedDenominator > 0) {
                double edgeCleanRatio = 1.0 - Math.min(1.0, (double) edgeMistakes / aiAnalyzedDenominator);
                scoreVal = 100.0 * (0.60 * avgPassRatio + 0.40 * edgeCleanRatio);
            } else {
                scoreVal = 100.0 * avgPassRatio;
            }
            String conf = missingAiForAllFailures ? "LOW" : confidenceForCount(n);
            edgeDim = new DimensionScore((int) Math.round(scoreVal), conf, n);
        }

        // 2. timeComplexity
        DimensionScore timeDim;
        if (n == 0) {
            timeDim = new DimensionScore(null, "LOW", 0);
        } else {
            double tleRatio = (double) tleCount / n;
            double combinedIssueRatio = tleRatio;
            if (aiAnalyzedDenominator > 0) {
                double suboptimalRatio = Math.min(1.0, (double) suboptimalMistakes / aiAnalyzedDenominator);
                combinedIssueRatio = Math.min(1.0, tleRatio + suboptimalRatio * (1.0 - tleRatio));
            }
            int scoreVal = (int) Math.round(100.0 * (1.0 - combinedIssueRatio));
            String conf = missingAiForAllFailures ? "LOW" : confidenceForCount(n);
            timeDim = new DimensionScore(scoreVal, conf, n);
        }

        // 3. debuggingConsistency
        int distinctAttempted = attemptedQuestions.size();
        DimensionScore debugDim;
        if (distinctAttempted == 0) {
            debugDim = new DimensionScore(null, "LOW", 0);
        } else {
            int distinctSolved = solvedQuestions.size();
            double resolveRate = (double) distinctSolved / distinctAttempted;
            double efficiency = 0.0;
            if (distinctSolved > 0) {
                double solvedAttemptsSum = solvedQuestions.stream()
                        .mapToInt(qId -> attemptsPerQuestion.getOrDefault(qId, 1))
                        .sum();
                double avgAttemptsToSolve = solvedAttemptsSum / distinctSolved;
                efficiency = Math.min(1.0, 2.0 / Math.max(1.0, avgAttemptsToSolve));
            }
            int scoreVal = (int) Math.round(100.0 * (0.70 * resolveRate + 0.30 * efficiency));
            debugDim = new DimensionScore(scoreVal, confidenceForCount(distinctAttempted), distinctAttempted);
        }

        // 4. hintIndependence
        DimensionScore hintDim;
        if (distinctAttempted == 0) {
            hintDim = new DimensionScore(null, "LOW", 0);
        } else {
            List<AiHint> hints = hintRepository.findByUserId(userId);
            double weightedHints = 0.0;
            for (AiHint h : hints) {
                weightedHints += switch (h.getHintLevel()) {
                    case 1 -> 0.25;
                    case 2 -> 0.50;
                    default -> 1.00;
                };
            }
            double ratio = Math.min(1.0, weightedHints / (distinctAttempted * 1.5));
            int scoreVal = (int) Math.round(100.0 * Math.max(0.0, 1.0 - ratio));
            hintDim = new DimensionScore(scoreVal, confidenceForCount(distinctAttempted), distinctAttempted);
        }

        Map<String, DimensionScore> dimensions = new LinkedHashMap<>();
        dimensions.put("edgeCaseAwareness", edgeDim);
        dimensions.put("timeComplexity", timeDim);
        dimensions.put("debuggingConsistency", debugDim);
        dimensions.put("hintIndependence", hintDim);

        List<Integer> confidentScores = new ArrayList<>();
        for (DimensionScore d : dimensions.values()) {
            if (!"LOW".equals(d.confidence()) && d.score() != null) {
                confidentScores.add(d.score());
            }
        }
        Integer overallScore = confidentScores.isEmpty()
                ? null
                : (int) Math.round(confidentScores.stream().mapToInt(Integer::intValue).average().orElse(0.0));

        return new ComputedDnaMetrics(overallScore, n, distinctAttempted, dimensions);
    }

    static String confidenceForCount(int sampleSize) {
        if (sampleSize < 3) {
            return "LOW";
        }
        if (sampleSize <= 7) {
            return "MEDIUM";
        }
        return "HIGH";
    }

    public record DimensionScore(
            Integer score,
            String confidence,
            int sampleSize
    ) {
    }

    public record ComputedDnaMetrics(
            Integer overallScore,
            int totalSubmissionsAnalyzed,
            int distinctQuestionsAttempted,
            Map<String, DimensionScore> dimensions
    ) {
    }

    public record DnaProfileResponse(
            Integer overallScore,
            int totalAttemptsAnalyzed,
            int completionPercentage,
            long solvedCount,
            long attemptedCount,
            long totalQuestions,
            String evidenceNotice,
            Map<String, DimensionScore> dimensions,
            List<TopicResponse> topicMastery,
            List<MistakePatternResponse> confirmedPatterns,
            List<MistakePatternResponse> emergingPatterns
    ) {
    }

    public record DnaSnapshotResponse(
            UUID id,
            UUID submissionId,
            Integer overallScore,
            int totalAttemptsAnalyzed,
            Map<String, Object> dimensions,
            Instant capturedAt
    ) {
    }

    public record RecommendationResult(
            String summary,
            List<FastApiRecommendationItem> recommendations
    ) {
    }
}
