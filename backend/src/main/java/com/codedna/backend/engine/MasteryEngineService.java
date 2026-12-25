package com.codedna.backend.engine;

import com.codedna.backend.mistake.AiAnalysisService;
import com.codedna.backend.mistake.MistakePattern;
import com.codedna.backend.mistake.MistakePatternCleanQuestion;
import com.codedna.backend.mistake.MistakePatternCleanQuestionRepository;
import com.codedna.backend.mistake.MistakePatternRepository;
import com.codedna.backend.mistake.MistakePatternTransition;
import com.codedna.backend.mistake.MistakePatternTransitionRepository;
import com.codedna.backend.question.Question;
import com.codedna.backend.question.QuestionRepository;
import com.codedna.backend.question.Topic;
import com.codedna.backend.submission.Submission;
import com.codedna.backend.submission.SubmissionStatus;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Evaluates clean ACCEPTED submissions against active mistake patterns
 * and drives evidence-based IMPROVING -> MASTERED transitions.
 */
@Service
public class MasteryEngineService {

    private final MistakePatternRepository patternRepository;
    private final MistakePatternCleanQuestionRepository cleanQuestionRepository;
    private final MistakePatternTransitionRepository transitionRepository;
    private final QuestionRepository questionRepository;

    public MasteryEngineService(
            MistakePatternRepository patternRepository,
            MistakePatternCleanQuestionRepository cleanQuestionRepository,
            MistakePatternTransitionRepository transitionRepository,
            QuestionRepository questionRepository) {
        this.patternRepository = patternRepository;
        this.cleanQuestionRepository = cleanQuestionRepository;
        this.transitionRepository = transitionRepository;
        this.questionRepository = questionRepository;
    }

    @Transactional
    public void evaluateCleanAttempt(UUID userId, Submission submission) {
        if (submission == null || submission.getStatus() != SubmissionStatus.ACCEPTED) {
            return;
        }

        List<MistakePattern> activePatterns = patternRepository.findActivePatternsForUpdate(userId);
        if (activePatterns.isEmpty()) {
            return;
        }

        Question question = questionRepository.findById(submission.getQuestionId()).orElse(null);
        if (question == null) {
            return;
        }

        Set<Long> questionTopicIds = question.getTopics().stream()
                .map(Topic::getId)
                .collect(Collectors.toSet());
        Instant attemptTime = submission.getSubmittedAt() != null
                ? submission.getSubmittedAt()
                : Instant.now();

        for (MistakePattern pattern : activePatterns) {
            boolean topicMatches = pattern.getTopicId() == null
                    || questionTopicIds.contains(pattern.getTopicId());
            if (!topicMatches) {
                continue;
            }
            if (pattern.getLastSeenAt() != null && !attemptTime.isAfter(pattern.getLastSeenAt())) {
                continue;
            }

            MistakePatternCleanQuestion.Key key = new MistakePatternCleanQuestion.Key(
                    pattern.getId(), question.getId());
            if (cleanQuestionRepository.existsById(key)) {
                // Duplicate ACCEPTED submissions on the same question must not inflate mastery.
                continue;
            }

            cleanQuestionRepository.save(new MistakePatternCleanQuestion(
                    pattern.getId(),
                    question.getId(),
                    submission.getId(),
                    submission.getCompletedAt()));

            int cleanCount = (int) cleanQuestionRepository.countByIdPatternId(pattern.getId());
            pattern.setConsecutiveCleanAttempts(cleanCount);

            String previousStatus = pattern.getStatus();
            String nextStatus = previousStatus;
            if (cleanCount >= AiAnalysisService.CLEAN_STREAK_TARGET) {
                nextStatus = "MASTERED";
            } else if (cleanCount >= 1) {
                nextStatus = "IMPROVING";
            }

            if (!previousStatus.equals(nextStatus)) {
                pattern.setStatus(nextStatus);
                MistakePatternTransition transition = new MistakePatternTransition();
                transition.setId(UUID.randomUUID());
                transition.setPatternId(pattern.getId());
                transition.setFromStatus(previousStatus);
                transition.setToStatus(nextStatus);
                transition.setTriggerSubmissionId(submission.getId());
                transition.setTriggerQuestionId(question.getId());
                transition.setReason("Solved relevant distinct question '"
                        + question.getTitle()
                        + "' cleanly (" + cleanCount + "/"
                        + AiAnalysisService.CLEAN_STREAK_TARGET + " clean streak).");
                transition.setCreatedAt(Instant.now());
                transitionRepository.save(transition);
            }

            patternRepository.save(pattern);
        }
    }
}

