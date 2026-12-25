package com.codedna.backend.question;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.common.ResourceNotFoundException;
import com.codedna.backend.question.dto.PageResponse;
import com.codedna.backend.question.dto.ProgressSummaryResponse;
import com.codedna.backend.question.dto.QuestionSummaryResponse;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuestionProgressServiceTest {

    private QuestionRepository questionRepository;
    private BookmarkRepository bookmarkRepository;
    private UserQuestionProgressRepository progressRepository;
    private QuestionService questionService;
    private QuestionProgressService progressService;

    private UserPrincipal user;
    private UUID qId;

    @BeforeEach
    void setUp() {
        questionRepository = mock(QuestionRepository.class);
        bookmarkRepository = mock(BookmarkRepository.class);
        progressRepository = mock(UserQuestionProgressRepository.class);
        questionService = mock(QuestionService.class);
        progressService = new QuestionProgressService(
                questionRepository, bookmarkRepository, progressRepository, questionService);

        user = new UserPrincipal(UUID.randomUUID(), "student1", Role.USER);
        qId = UUID.randomUUID();
    }

    @Test
    void addAndRemoveBookmarkAreIdempotentAndHideUnpublishedQuestions() {
        Question visible = new Question();
        visible.setId(qId);
        visible.setPublished(true);
        UserQuestionKey key = new UserQuestionKey(user.id(), qId);

        when(questionRepository.findById(qId)).thenReturn(Optional.of(visible));
        when(questionService.canViewQuestion(visible, user)).thenReturn(true);
        when(bookmarkRepository.existsById(key)).thenReturn(false).thenReturn(true);

        // First add saves, second add is idempotent (no duplicate insert).
        progressService.addBookmark(user, qId);
        progressService.addBookmark(user, qId);
        verify(bookmarkRepository, org.mockito.Mockito.times(1)).save(any(UserQuestionBookmark.class));

        // Remove deletes when present, no-op when absent.
        when(bookmarkRepository.existsById(key)).thenReturn(true).thenReturn(false);
        progressService.removeBookmark(user, qId);
        progressService.removeBookmark(user, qId);
        verify(bookmarkRepository, org.mockito.Mockito.times(1)).deleteById(key);

        // Private question cannot be bookmarked by non-owner.
        Question hidden = new Question();
        hidden.setId(UUID.randomUUID());
        hidden.setPublished(false);
        when(questionRepository.findById(hidden.getId())).thenReturn(Optional.of(hidden));
        when(questionService.canViewQuestion(hidden, user)).thenReturn(false);
        assertThatThrownBy(() -> progressService.addBookmark(user, hidden.getId()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listBookmarkedQuestionsDelegatesToQuestionServiceWithBookmarkedTrue() {
        PageResponse<QuestionSummaryResponse> expected = new PageResponse<>(List.of(), 0, 20, 0, 0);
        when(questionService.listQuestions(user, null, null, null, null, true, null, 0, 20, null))
                .thenReturn(expected);

        PageResponse<QuestionSummaryResponse> actual =
                progressService.listBookmarkedQuestions(user, 0, 20, null);

        assertThat(actual).isSameAs(expected);
        verify(questionService).listQuestions(user, null, null, null, null, true, null, 0, 20, null);
    }

    @Test
    void getProgressSummaryComputesCountsAndUnsolvedCorrectly() {
        when(questionRepository.countVisibleQuestions(user.id(), false)).thenReturn(12L);
        when(progressRepository.countVisibleByStatus(user.id(), "SOLVED", false)).thenReturn(3L);
        when(progressRepository.countVisibleByStatus(user.id(), "ATTEMPTED", false)).thenReturn(2L);
        when(bookmarkRepository.countVisibleBookmarks(user.id(), false)).thenReturn(4L);

        when(progressRepository.countVisibleSolvedByDifficulty(user.id(), "EASY", false)).thenReturn(2L);
        when(questionRepository.countVisibleByDifficulty("EASY", user.id(), false)).thenReturn(6L);
        when(progressRepository.countVisibleSolvedByDifficulty(user.id(), "MEDIUM", false)).thenReturn(1L);
        when(questionRepository.countVisibleByDifficulty("MEDIUM", user.id(), false)).thenReturn(6L);
        when(progressRepository.countVisibleSolvedByDifficulty(user.id(), "HARD", false)).thenReturn(0L);
        when(questionRepository.countVisibleByDifficulty("HARD", user.id(), false)).thenReturn(0L);

        ProgressSummaryResponse summary = progressService.getProgressSummary(user);

        assertThat(summary.totalQuestions()).isEqualTo(12L);
        assertThat(summary.solved()).isEqualTo(3L);
        assertThat(summary.attempted()).isEqualTo(2L);
        assertThat(summary.unsolved()).isEqualTo(7L);
        assertThat(summary.bookmarked()).isEqualTo(4L);
        assertThat(summary.easy().solved()).isEqualTo(2L);
        assertThat(summary.medium().total()).isEqualTo(6L);
    }

    @Test
    void recordSubmissionOutcomeNeverDowngradesSolvedToAttempted() {
        UserQuestionKey key = new UserQuestionKey(user.id(), qId);
        UserQuestionProgress existing = new UserQuestionProgress(key);
        existing.setStatus(ProgressStatus.UNSOLVED);

        when(progressRepository.findById(key)).thenReturn(Optional.of(existing));
        when(progressRepository.save(any(UserQuestionProgress.class))).thenAnswer(inv -> inv.getArgument(0));

        // 1. Failed attempt moves UNSOLVED -> ATTEMPTED.
        UserQuestionProgress afterFail = progressService.recordSubmissionOutcome(
                user.id(), qId, "WRONG_ANSWER", false);
        assertThat(afterFail.getStatus()).isEqualTo(ProgressStatus.ATTEMPTED);
        assertThat(afterFail.getAttemptsCount()).isEqualTo(1);
        assertThat(afterFail.getSolvedAt()).isNull();

        // 2. Accepted attempt moves ATTEMPTED -> SOLVED.
        UserQuestionProgress afterPass = progressService.recordSubmissionOutcome(
                user.id(), qId, "ACCEPTED", true);
        assertThat(afterPass.getStatus()).isEqualTo(ProgressStatus.SOLVED);
        assertThat(afterPass.getAttemptsCount()).isEqualTo(2);
        assertThat(afterPass.getSolvedAt()).isNotNull();

        // 3. Subsequent failed retry must NOT downgrade SOLVED -> ATTEMPTED!
        UserQuestionProgress afterRetryFail = progressService.recordSubmissionOutcome(
                user.id(), qId, "WRONG_ANSWER", false);
        assertThat(afterRetryFail.getStatus()).isEqualTo(ProgressStatus.SOLVED);
        assertThat(afterRetryFail.getAttemptsCount()).isEqualTo(3);
        verify(progressRepository, never()).deleteById(any());
    }
}

