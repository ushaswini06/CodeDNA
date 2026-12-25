package com.codedna.backend.question;

import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.common.ResourceNotFoundException;
import com.codedna.backend.question.dto.PageResponse;
import com.codedna.backend.question.dto.ProgressSummaryResponse;
import com.codedna.backend.question.dto.QuestionSummaryResponse;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages authenticated user bookmarks, progress summary counts, and provides
 * an internal outcome-recording hook for the upcoming Phase 2 submission module.
 */
@Service
public class QuestionProgressService {

    private final QuestionRepository questionRepository;
    private final BookmarkRepository bookmarkRepository;
    private final UserQuestionProgressRepository progressRepository;
    private final QuestionService questionService;

    public QuestionProgressService(
            QuestionRepository questionRepository,
            BookmarkRepository bookmarkRepository,
            UserQuestionProgressRepository progressRepository,
            QuestionService questionService) {
        this.questionRepository = questionRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.progressRepository = progressRepository;
        this.questionService = questionService;
    }

    @Transactional
    public void addBookmark(UserPrincipal principal, UUID questionId) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found."));
        if (!questionService.canViewQuestion(question, principal)) {
            throw new ResourceNotFoundException("Question not found.");
        }

        UserQuestionKey key = new UserQuestionKey(principal.id(), questionId);
        if (!bookmarkRepository.existsById(key)) {
            bookmarkRepository.save(new UserQuestionBookmark(key));
        }
    }

    @Transactional
    public void removeBookmark(UserPrincipal principal, UUID questionId) {
        UserQuestionKey key = new UserQuestionKey(principal.id(), questionId);
        if (bookmarkRepository.existsById(key)) {
            bookmarkRepository.deleteById(key);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<QuestionSummaryResponse> listBookmarkedQuestions(
            UserPrincipal principal, int page, int size, String sort) {
        return questionService.listQuestions(
                principal, null, null, null, null, true, null, page, size, sort);
    }

    @Transactional(readOnly = true)
    public ProgressSummaryResponse getProgressSummary(UserPrincipal principal) {
        UUID userId = principal.id();
        boolean isAdmin = principal.role() == Role.ADMIN;

        long total = questionRepository.countVisibleQuestions(userId, isAdmin);
        long solved = progressRepository.countVisibleByStatus(userId, ProgressStatus.SOLVED.name(), isAdmin);
        long attempted = progressRepository.countVisibleByStatus(userId, ProgressStatus.ATTEMPTED.name(), isAdmin);
        long unsolved = Math.max(0L, total - solved - attempted);
        long bookmarked = bookmarkRepository.countVisibleBookmarks(userId, isAdmin);

        return new ProgressSummaryResponse(
                total,
                solved,
                attempted,
                unsolved,
                bookmarked,
                new ProgressSummaryResponse.DifficultyCount(
                        progressRepository.countVisibleSolvedByDifficulty(userId, Difficulty.EASY.name(), isAdmin),
                        questionRepository.countVisibleByDifficulty(Difficulty.EASY.name(), userId, isAdmin)),
                new ProgressSummaryResponse.DifficultyCount(
                        progressRepository.countVisibleSolvedByDifficulty(userId, Difficulty.MEDIUM.name(), isAdmin),
                        questionRepository.countVisibleByDifficulty(Difficulty.MEDIUM.name(), userId, isAdmin)),
                new ProgressSummaryResponse.DifficultyCount(
                        progressRepository.countVisibleSolvedByDifficulty(userId, Difficulty.HARD.name(), isAdmin),
                        questionRepository.countVisibleByDifficulty(Difficulty.HARD.name(), userId, isAdmin)));
    }

    /**
     * Internal hook to be called by the Phase 2 submission module after Judge0 evaluation.
     * Rules:
     * - Infrastructure errors (INTERNAL_ERROR / EXECUTION_UNAVAILABLE) must NOT be passed here.
     * - Once status reaches SOLVED, later failed attempts NEVER downgrade it to ATTEMPTED.
     */
    @Transactional
    public UserQuestionProgress recordSubmissionOutcome(
            UUID userId, UUID questionId, String verdict, boolean accepted) {
        UserQuestionKey key = new UserQuestionKey(userId, questionId);
        UserQuestionProgress progress = progressRepository.findById(key)
                .orElseGet(() -> new UserQuestionProgress(key));

        Instant now = Instant.now();
        progress.setAttemptsCount(progress.getAttemptsCount() + 1);
        progress.setLastVerdict(verdict);
        progress.setLastAttemptedAt(now);

        if (accepted) {
            progress.setStatus(ProgressStatus.SOLVED);
            if (progress.getSolvedAt() == null) {
                progress.setSolvedAt(now);
            }
        } else if (progress.getStatus() != ProgressStatus.SOLVED) {
            progress.setStatus(ProgressStatus.ATTEMPTED);
        }

        return progressRepository.save(progress);
    }
}

