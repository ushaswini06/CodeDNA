package com.codedna.backend.hint;

import com.codedna.backend.aiclient.AiServiceClient;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiHintRequest;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiHintResponse;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.common.ResourceNotFoundException;
import com.codedna.backend.hint.dto.HintDtos.HintResponse;
import com.codedna.backend.hint.dto.HintDtos.RequestHintPayload;
import com.codedna.backend.question.Question;
import com.codedna.backend.question.QuestionRepository;
import com.codedna.backend.question.QuestionService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HintService {

    private final AiHintRepository hintRepository;
    private final QuestionRepository questionRepository;
    private final QuestionService questionService;
    private final AiServiceClient aiServiceClient;

    public HintService(
            AiHintRepository hintRepository,
            QuestionRepository questionRepository,
            QuestionService questionService,
            AiServiceClient aiServiceClient) {
        this.hintRepository = hintRepository;
        this.questionRepository = questionRepository;
        this.questionService = questionService;
        this.aiServiceClient = aiServiceClient;
    }

    @Transactional
    public HintResponse requestHint(UserPrincipal principal, RequestHintPayload payload) {
        Question question = loadVisibleQuestion(payload.questionId(), principal);

        Optional<AiHint> existing = hintRepository.findByUserIdAndQuestionIdAndHintLevel(
                principal.id(), question.getId(), payload.hintLevel());
        if (existing.isPresent()) {
            return toResponse(existing.get(), true);
        }

        List<String> previousHints = hintRepository
                .findByUserIdAndQuestionIdOrderByHintLevelAsc(principal.id(), question.getId())
                .stream()
                .filter(h -> h.getHintLevel() < payload.hintLevel())
                .map(AiHint::getHintText)
                .toList();

        FastApiHintResponse aiResp = aiServiceClient.generateHint(new FastApiHintRequest(
                question.getTitle(),
                question.getDescription(),
                payload.language(),
                payload.currentCode() != null ? payload.currentCode() : "",
                payload.hintLevel(),
                previousHints));

        AiHint entity = new AiHint();
        entity.setId(UUID.randomUUID());
        entity.setUserId(principal.id());
        entity.setQuestionId(question.getId());
        entity.setSubmissionId(payload.submissionId());
        entity.setHintLevel(payload.hintLevel());
        entity.setTitle(aiResp.title());
        entity.setHintText(aiResp.hint());
        entity.setFocusArea(aiResp.focusArea());
        entity.setNextStepQuestion(aiResp.nextStepQuestion());
        entity.setCreatedAt(Instant.now());

        hintRepository.save(entity);
        return toResponse(entity, false);
    }

    @Transactional(readOnly = true)
    public List<HintResponse> listUnlockedHints(UserPrincipal principal, UUID questionId) {
        loadVisibleQuestion(questionId, principal);
        return hintRepository
                .findByUserIdAndQuestionIdOrderByHintLevelAsc(principal.id(), questionId)
                .stream()
                .map(h -> toResponse(h, true))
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

    private static HintResponse toResponse(AiHint entity, boolean cached) {
        return new HintResponse(
                entity.getId(),
                entity.getQuestionId(),
                entity.getHintLevel(),
                entity.getTitle(),
                entity.getHintText(),
                entity.getFocusArea(),
                entity.getNextStepQuestion(),
                cached,
                entity.getCreatedAt());
    }
}

