package com.codedna.backend.mistake;

import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.CodeReviewResponse;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.MistakeEventResponse;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.MistakeHistoryItemResponse;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.MistakePatternResponse;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.PatternTransitionResponse;
import com.codedna.backend.mistake.dto.AiAnalysisDtos.RequestCodeReviewPayload;
import com.codedna.backend.question.dto.PageResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AiAnalysisController {

    private final AiAnalysisService aiAnalysisService;

    public AiAnalysisController(AiAnalysisService aiAnalysisService) {
        this.aiAnalysisService = aiAnalysisService;
    }

    @PostMapping("/ai/reviews")
    public ResponseEntity<CodeReviewResponse> reviewCode(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RequestCodeReviewPayload payload) {
        return ResponseEntity.ok(aiAnalysisService.reviewCode(principal, payload));
    }

    @GetMapping("/ai/reviews")
    public ResponseEntity<List<CodeReviewResponse>> listReviews(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam UUID questionId) {
        return ResponseEntity.ok(aiAnalysisService.listCodeReviews(principal, questionId));
    }

    @PostMapping("/mistakes/analyze/{submissionId}")
    public ResponseEntity<MistakeEventResponse> analyzeSubmission(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID submissionId) {
        return ResponseEntity.ok(aiAnalysisService.analyzeSubmissionMistake(principal, submissionId));
    }

    @GetMapping("/mistakes/submissions/{submissionId}")
    public ResponseEntity<MistakeEventResponse> getSubmissionMistake(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID submissionId) {
        return ResponseEntity.ok(aiAnalysisService.getSubmissionMistake(principal, submissionId));
    }

    @GetMapping("/mistakes")
    public ResponseEntity<PageResponse<MistakeHistoryItemResponse>> listMistakeHistory(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String topicSlug,
            @RequestParam(required = false) String mistakeCode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
                aiAnalysisService.listMistakeHistory(principal, topicSlug, mistakeCode, page, size));
    }

    @GetMapping("/mistakes/patterns")
    public ResponseEntity<List<MistakePatternResponse>> listPatterns(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(aiAnalysisService.listPatterns(principal));
    }

    @GetMapping("/mistakes/patterns/{patternId}/transitions")
    public ResponseEntity<List<PatternTransitionResponse>> listPatternTransitions(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID patternId) {
        return ResponseEntity.ok(aiAnalysisService.listPatternTransitions(principal, patternId));
    }
}

