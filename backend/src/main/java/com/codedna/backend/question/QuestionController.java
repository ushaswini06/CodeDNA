package com.codedna.backend.question;

import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.question.dto.PageResponse;
import com.codedna.backend.question.dto.ProgressSummaryResponse;
import com.codedna.backend.question.dto.QuestionDetailResponse;
import com.codedna.backend.question.dto.QuestionSummaryResponse;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authenticated candidate endpoints for browsing, filtering, searching, and bookmarking
 * DSA questions. Hidden test cases are never returned by any method in this controller.
 */
@RestController
@RequestMapping("/api/v1")
public class QuestionController {

    private final QuestionService questionService;
    private final QuestionProgressService progressService;

    public QuestionController(
            QuestionService questionService,
            QuestionProgressService progressService) {
        this.questionService = questionService;
        this.progressService = progressService;
    }

    @GetMapping("/questions")
    public ResponseEntity<PageResponse<QuestionSummaryResponse>> listQuestions(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) String topicSlug,
            @RequestParam(required = false) ProgressStatus status,
            @RequestParam(required = false) QuestionSource source,
            @RequestParam(required = false) Boolean bookmarked,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ResponseEntity.ok(questionService.listQuestions(
                principal, difficulty, topicSlug, status, source, bookmarked, search,
                page, size, sort));
    }

    @GetMapping("/questions/progress/summary")
    public ResponseEntity<ProgressSummaryResponse> getProgressSummary(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(progressService.getProgressSummary(principal));
    }

    @GetMapping("/questions/{slug}")
    public ResponseEntity<QuestionDetailResponse> getQuestionBySlug(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String slug) {
        return ResponseEntity.ok(questionService.getQuestionBySlug(principal, slug));
    }

    @PostMapping("/questions/{questionId}/bookmark")
    public ResponseEntity<Void> addBookmark(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID questionId) {
        progressService.addBookmark(principal, questionId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @DeleteMapping("/questions/{questionId}/bookmark")
    public ResponseEntity<Void> removeBookmark(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID questionId) {
        progressService.removeBookmark(principal, questionId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/bookmarks")
    public ResponseEntity<PageResponse<QuestionSummaryResponse>> listBookmarks(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ResponseEntity.ok(progressService.listBookmarkedQuestions(
                principal, page, size, sort));
    }
}

