package com.codedna.backend.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MasteryEngineServiceTest {

    @Mock
    private MistakePatternRepository patternRepository;
    @Mock
    private MistakePatternCleanQuestionRepository cleanQuestionRepository;
    @Mock
    private MistakePatternTransitionRepository transitionRepository;
    @Mock
    private QuestionRepository questionRepository;

    private MasteryEngineService masteryService;
    private UUID userId;
    private MistakePattern pattern;
    private Topic twoPointersTopic;
    private Topic graphsTopic;

    @BeforeEach
    void setUp() {
        masteryService = new MasteryEngineService(
                patternRepository, cleanQuestionRepository, transitionRepository, questionRepository);
        userId = UUID.randomUUID();

        twoPointersTopic = new Topic();
        twoPointersTopic.setId(2L);
        twoPointersTopic.setSlug("two-pointers");

        graphsTopic = new Topic();
        graphsTopic.setId(5L);
        graphsTopic.setSlug("graphs");

        pattern = new MistakePattern();
        pattern.setId(UUID.randomUUID());
        pattern.setUserId(userId);
        pattern.setMistakeTypeId(1L);
        pattern.setTopicId(2L);
        pattern.setStatus("CONFIRMED_PATTERN");
        pattern.setLastSeenAt(Instant.parse("2026-12-25T10:00:00Z"));
    }

    @Test
    void irrelevantTopicDoesNotIncrementCleanAttempts() {
        Question graphQuestion = new Question();
        graphQuestion.setId(UUID.randomUUID());
        graphQuestion.setTitle("Number of Islands");
        graphQuestion.setTopics(Set.of(graphsTopic));

        Submission sub = acceptedSubmission(graphQuestion.getId(), Instant.parse("2026-12-25T11:00:00Z"));

        when(patternRepository.findActivePatternsForUpdate(userId)).thenReturn(List.of(pattern));
        when(questionRepository.findById(graphQuestion.getId())).thenReturn(Optional.of(graphQuestion));

        masteryService.evaluateCleanAttempt(userId, sub);

        assertThat(pattern.getConsecutiveCleanAttempts()).isZero();
        assertThat(pattern.getStatus()).isEqualTo("CONFIRMED_PATTERN");
        verify(cleanQuestionRepository, never()).save(any());
    }

    @Test
    void duplicateQuestionSubmissionDoesNotInflateCleanStreak() {
        Question q = new Question();
        q.setId(UUID.randomUUID());
        q.setTitle("Container With Most Water");
        q.setTopics(Set.of(twoPointersTopic));

        Submission sub = acceptedSubmission(q.getId(), Instant.parse("2026-12-25T11:00:00Z"));

        when(patternRepository.findActivePatternsForUpdate(userId)).thenReturn(List.of(pattern));
        when(questionRepository.findById(q.getId())).thenReturn(Optional.of(q));
        when(cleanQuestionRepository.existsById(new MistakePatternCleanQuestion.Key(pattern.getId(), q.getId())))
                .thenReturn(true);

        masteryService.evaluateCleanAttempt(userId, sub);

        verify(cleanQuestionRepository, never()).save(any());
        verify(transitionRepository, never()).save(any());
    }

    @Test
    void transitionsToImprovingAndMasteredAcrossThreeDistinctQuestions() {
        Question q3 = new Question();
        q3.setId(UUID.randomUUID());
        q3.setTitle("3Sum");
        q3.setTopics(Set.of(twoPointersTopic));

        pattern.setStatus("IMPROVING");
        pattern.setConsecutiveCleanAttempts(2);

        Submission sub = acceptedSubmission(q3.getId(), Instant.parse("2026-12-25T12:00:00Z"));

        when(patternRepository.findActivePatternsForUpdate(userId)).thenReturn(List.of(pattern));
        when(questionRepository.findById(q3.getId())).thenReturn(Optional.of(q3));
        when(cleanQuestionRepository.existsById(any())).thenReturn(false);
        when(cleanQuestionRepository.countByIdPatternId(pattern.getId())).thenReturn(3L);

        masteryService.evaluateCleanAttempt(userId, sub);

        assertThat(pattern.getConsecutiveCleanAttempts()).isEqualTo(3);
        assertThat(pattern.getStatus()).isEqualTo("MASTERED");
        verify(transitionRepository).save(any(MistakePatternTransition.class));
    }

    private Submission acceptedSubmission(UUID questionId, Instant submittedAt) {
        Submission sub = new Submission();
        sub.setId(UUID.randomUUID());
        sub.setUserId(userId);
        sub.setQuestionId(questionId);
        sub.setStatus(SubmissionStatus.ACCEPTED);
        sub.setSubmittedAt(submittedAt);
        sub.setCompletedAt(submittedAt.plusSeconds(3));
        return sub;
    }
}

