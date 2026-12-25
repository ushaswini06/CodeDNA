package com.codedna.backend.mistake;

import com.codedna.backend.aiclient.AiServiceClient;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiCodeReviewRequest;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiCodeReviewResponse;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiMistakeRequest;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiMistakeResponse;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.common.ResourceNotFoundException;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.CodeReviewResponse;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.MistakeEventResponse;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.MistakePatternResponse;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.RequestCodeReviewPayload;
import com.codedna.backend.question.Question;
import com.codedna.backend.question.QuestionRepository;
import com.codedna.backend.question.QuestionService;
import com.codedna.backend.question.Topic;
import com.codedna.backend.question.TopicRepository;
import com.codedna.backend.submission.Submission;
import com.codedna.backend.submission.SubmissionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AiAnalysisService {

    private static final String SINGLE_ATTEMPT_DISCLAIMER =
            "Observed in a single submission; multiple attempts across distinct questions are required before confirming a recurring blind spot.";

    private final AiServiceClient aiServiceClient;
    private final QuestionRepository questionRepository;
    private final QuestionService questionService;
    private final SubmissionRepository submissionRepository;
    private final CodeReviewRepository codeReviewRepository;
    private final MistakeTypeRepository mistakeTypeRepository;
    private final MistakeEventRepository mistakeEventRepository;
    private final MistakePatternRepository mistakePatternRepository;
    private final MistakePatternQuestionRepository patternQuestionRepository;
    private final TopicRepository topicRepository;

    public AiAnalysisService(
            AiServiceClient aiServiceClient,
            QuestionRepository questionRepository,
            QuestionService questionService,
            SubmissionRepository submissionRepository,
            CodeReviewRepository codeReviewRepository,
            MistakeTypeRepository mistakeTypeRepository,
            MistakeEventRepository mistakeEventRepository,
            MistakePatternRepository mistakePatternRepository,
            MistakePatternQuestionRepository patternQuestionRepository,
            TopicRepository topicRepository) {
        this.aiServiceClient = aiServiceClient;
        this.questionRepository = questionRepository;
        this.questionService = questionService;
        this.submissionRepository = submissionRepository;
        this.codeReviewRepository = codeReviewRepository;
        this.mistakeTypeRepository = mistakeTypeRepository;
        this.mistakeEventRepository = mistakeEventRepository;
        this.mistakePatternRepository = mistakePatternRepository;
        this.patternQuestionRepository = patternQuestionRepository;
        this.topicRepository = topicRepository;
    }

    @Transactional
    public CodeReviewResponse reviewCode(UserPrincipal principal, RequestCodeReviewPayload payload) {
        Question question = loadVisibleQuestion(payload.questionId(), principal);

        String verdict = null;
        Integer runtimeMs = null;
        Integer memoryKb = null;
        if (payload.submissionId() != null) {
            Submission sub = submissionRepository.findByIdAndUserId(payload.submissionId(), principal.id())
                    .orElseThrow(() -> new ResourceNotFoundException("Submission not found."));
            verdict = sub.getStatus().name();
            runtimeMs = sub.getRuntimeMs();
            memoryKb = sub.getMemoryKb();
        }

        FastApiCodeReviewResponse aiResp = aiServiceClient.reviewCode(new FastApiCodeReviewRequest(
                question.getTitle(),
                question.getDescription(),
                payload.language(),
                payload.sourceCode(),
                verdict,
                runtimeMs,
                memoryKb,
                payload.approachNotes()));

        CodeReview entity = new CodeReview();
        entity.setId(UUID.randomUUID());
        entity.setUserId(principal.id());
        entity.setQuestionId(question.getId());
        entity.setSubmissionId(payload.submissionId());
        entity.setLanguage(payload.language());
        entity.setCorrectnessAssessment(aiResp.correctnessAssessment());
        entity.setTimeComplexity(aiResp.timeComplexity());
        entity.setSpaceComplexity(aiResp.spaceComplexity());
        entity.setReadabilityScore(aiResp.readabilityScore());
        entity.setStrengths(aiResp.strengths());
        entity.setEdgeCaseGaps(aiResp.edgeCaseGaps());
        entity.setImprovements(aiResp.improvementSuggestions());
        entity.setCreatedAt(Instant.now());

        codeReviewRepository.save(entity);
        return toCodeReviewResponse(entity);
    }

    @Transactional(readOnly = true)
    public List<CodeReviewResponse> listCodeReviews(UserPrincipal principal, UUID questionId) {
        loadVisibleQuestion(questionId, principal);
        return codeReviewRepository
                .findTop10ByUserIdAndQuestionIdOrderByCreatedAtDesc(principal.id(), questionId)
                .stream()
                .map(AiAnalysisService::toCodeReviewResponse)
                .toList();
    }

    @Transactional
    public MistakeEventResponse analyzeSubmissionMistake(UserPrincipal principal, UUID submissionId) {
        Submission submission = submissionRepository.findByIdAndUserId(submissionId, principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("Submission not found."));

        Optional<MistakeEvent> existing = mistakeEventRepository
                .findBySubmissionIdAndUserId(submissionId, principal.id());
        if (existing.isPresent()) {
            MistakeType type = mistakeTypeRepository.findById(existing.get().getMistakeTypeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Mistake type not found."));
            return toMistakeEventResponse(existing.get(), type);
        }

        Question question = loadVisibleQuestion(submission.getQuestionId(), principal);
        List<String> topicSlugs = question.getTopics().stream().map(Topic::getSlug).toList();
        Long primaryTopicId = question.getTopics().stream().findFirst().map(Topic::getId).orElse(null);

        FastApiMistakeResponse aiResp = aiServiceClient.analyzeMistake(new FastApiMistakeRequest(
                question.getTitle(),
                question.getDescription(),
                topicSlugs,
                submission.getLanguage(),
                submission.getSourceCode(),
                submission.getStatus().name(),
                submission.getCompileOutput(),
                null,
                submission.getPassedTests(),
                submission.getTotalTests(),
                submission.getApproachNotes()));

        MistakeType mistakeType = mistakeTypeRepository.findByCode(aiResp.mistakeCode())
                .or(() -> mistakeTypeRepository.findByCode("LOGIC_ERROR"))
                .orElseThrow(() -> new ResourceNotFoundException("Mistake type not configured."));

        MistakeEvent event = new MistakeEvent();
        event.setId(UUID.randomUUID());
        event.setUserId(principal.id());
        event.setSubmissionId(submission.getId());
        event.setQuestionId(question.getId());
        event.setTopicId(primaryTopicId);
        event.setMistakeTypeId(mistakeType.getId());
        event.setExplanation(aiResp.explanation());
        event.setEvidence(aiResp.evidence());
        event.setConfidenceScore(BigDecimal.valueOf(aiResp.confidenceScore()).setScale(3, RoundingMode.HALF_UP));
        event.setRemediationTip(aiResp.remediationTip());
        event.setCreatedAt(Instant.now());
        mistakeEventRepository.save(event);

        if (!"NONE".equalsIgnoreCase(mistakeType.getCode())) {
            updatePattern(principal.id(), mistakeType.getId(), primaryTopicId, question.getId());
        }

        return toMistakeEventResponse(event, mistakeType);
    }

    @Transactional(readOnly = true)
    public MistakeEventResponse getSubmissionMistake(UserPrincipal principal, UUID submissionId) {
        MistakeEvent event = mistakeEventRepository
                .findBySubmissionIdAndUserId(submissionId, principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("Mistake analysis not found for submission."));
        MistakeType type = mistakeTypeRepository.findById(event.getMistakeTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Mistake type not found."));
        return toMistakeEventResponse(event, type);
    }

    @Transactional(readOnly = true)
    public List<MistakePatternResponse> listPatterns(UserPrincipal principal) {
        List<MistakePattern> patterns = mistakePatternRepository
                .findByUserIdOrderByOccurrenceCountDescLastSeenAtDesc(principal.id());
        if (patterns.isEmpty()) {
            return List.of();
        }

        Map<Long, MistakeType> typesById = mistakeTypeRepository.findAll().stream()
                .collect(Collectors.toMap(MistakeType::getId, Function.identity()));
        Map<Long, Topic> topicsById = topicRepository.findAll().stream()
                .collect(Collectors.toMap(Topic::getId, Function.identity()));

        return patterns.stream().map(p -> {
            MistakeType mt = typesById.get(p.getMistakeTypeId());
            Topic topic = p.getTopicId() != null ? topicsById.get(p.getTopicId()) : null;
            return new MistakePatternResponse(
                    p.getId(),
                    mt != null ? mt.getCode() : "UNKNOWN",
                    mt != null ? mt.getName() : "Unknown Pattern",
                    topic != null ? topic.getSlug() : null,
                    topic != null ? topic.getName() : "General",
                    p.getOccurrenceCount(),
                    p.getDistinctQuestionsCount(),
                    p.getConsecutiveCleanAttempts(),
                    p.getConfidenceLevel(),
                    p.getStatus(),
                    p.getFirstSeenAt(),
                    p.getLastSeenAt());
        }).toList();
    }

    private void updatePattern(UUID userId, Long mistakeTypeId, Long topicId, UUID questionId) {
        Instant now = Instant.now();
        MistakePattern pattern = mistakePatternRepository
                .findByUserAndTypeAndTopic(userId, mistakeTypeId, topicId)
                .orElseGet(() -> {
                    MistakePattern created = new MistakePattern();
                    created.setId(UUID.randomUUID());
                    created.setUserId(userId);
                    created.setMistakeTypeId(mistakeTypeId);
                    created.setTopicId(topicId);
                    created.setOccurrenceCount(0);
                    created.setDistinctQuestionsCount(0);
                    created.setFirstSeenAt(now);
                    return created;
                });

        pattern.setOccurrenceCount(pattern.getOccurrenceCount() + 1);
        pattern.setConsecutiveCleanAttempts(0);
        pattern.setLastSeenAt(now);
        mistakePatternRepository.save(pattern);

        MistakePatternQuestion.Key pqKey = new MistakePatternQuestion.Key(pattern.getId(), questionId);
        if (!patternQuestionRepository.existsById(pqKey)) {
            patternQuestionRepository.save(new MistakePatternQuestion(pattern.getId(), questionId));
        }

        int distinctCount = (int) patternQuestionRepository.countByIdPatternId(pattern.getId());
        pattern.setDistinctQuestionsCount(distinctCount);

        if (distinctCount >= 2 && pattern.getOccurrenceCount() >= 3) {
            pattern.setStatus("CONFIRMED_PATTERN");
            pattern.setConfidenceLevel("HIGH");
        } else if (pattern.getOccurrenceCount() >= 2) {
            pattern.setStatus("EMERGING");
            pattern.setConfidenceLevel("MEDIUM");
        } else {
            pattern.setStatus("OBSERVED");
            pattern.setConfidenceLevel("LOW");
        }
        mistakePatternRepository.save(pattern);
    }

    private Question loadVisibleQuestion(UUID questionId, UserPrincipal principal) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found."));
        if (!questionService.canViewQuestion(question, principal)) {
            throw new ResourceNotFoundException("Question not found.");
        }
        return question;
    }

    private static CodeReviewResponse toCodeReviewResponse(CodeReview entity) {
        return new CodeReviewResponse(
                entity.getId(),
                entity.getQuestionId(),
                entity.getSubmissionId(),
                entity.getLanguage(),
                entity.getCorrectnessAssessment(),
                entity.getTimeComplexity(),
                entity.getSpaceComplexity(),
                entity.getReadabilityScore(),
                entity.getStrengths(),
                entity.getEdgeCaseGaps(),
                entity.getImprovements(),
                entity.getCreatedAt());
    }

    private static MistakeEventResponse toMistakeEventResponse(MistakeEvent event, MistakeType type) {
        return new MistakeEventResponse(
                event.getId(),
                event.getSubmissionId(),
                event.getQuestionId(),
                type.getCode(),
                type.getName(),
                event.getExplanation(),
                event.getEvidence(),
                event.getConfidenceScore().doubleValue(),
                event.getRemediationTip(),
                SINGLE_ATTEMPT_DISCLAIMER,
                event.getCreatedAt());
    }
}

