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
import com.codedna.backend.mistake.AiAnalysisService;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.MistakePatternResponse;
import com.codedna.backend.question.QuestionProgressService;
import com.codedna.backend.question.QuestionService;
import com.codedna.backend.question.dto.ProgressSummaryResponse;
import com.codedna.backend.question.dto.TopicResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DnaService {

    private final QuestionProgressService progressService;
    private final QuestionService questionService;
    private final AiAnalysisService aiAnalysisService;
    private final AiServiceClient aiServiceClient;
    private final UserRepository userRepository;

    public DnaService(
            QuestionProgressService progressService,
            QuestionService questionService,
            AiAnalysisService aiAnalysisService,
            AiServiceClient aiServiceClient,
            UserRepository userRepository) {
        this.progressService = progressService;
        this.questionService = questionService;
        this.aiAnalysisService = aiAnalysisService;
        this.aiServiceClient = aiServiceClient;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public DnaProfileResponse getDnaProfile(UserPrincipal principal) {
        ProgressSummaryResponse summary = progressService.getProgressSummary(principal);
        List<TopicResponse> topics = questionService.listTopics(principal);
        List<MistakePatternResponse> patterns = aiAnalysisService.listPatterns(principal);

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
                overallCompletion,
                summary.solved(),
                summary.attempted(),
                totalQuestions,
                "DNA insights combine your solved progress across "
                        + topics.size() + " topics with multi-attempt mistake evidence.",
                topics,
                confirmed,
                emerging);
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

    public record DnaProfileResponse(
            int completionPercentage,
            long solvedCount,
            long attemptedCount,
            long totalQuestions,
            String evidenceNotice,
            List<TopicResponse> topicMastery,
            List<MistakePatternResponse> confirmedPatterns,
            List<MistakePatternResponse> emergingPatterns
    ) {
    }

    public record RecommendationResult(
            String summary,
            List<FastApiRecommendationItem> recommendations
    ) {
    }
}

