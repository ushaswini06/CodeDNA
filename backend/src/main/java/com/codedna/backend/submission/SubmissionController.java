package com.codedna.backend.submission;

import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.question.dto.PageResponse;
import com.codedna.backend.submission.dto.CreateSubmissionRequest;
import com.codedna.backend.submission.dto.RunCodeRequest;
import com.codedna.backend.submission.dto.RunCodeResponse;
import com.codedna.backend.submission.dto.SubmissionResponse;
import com.codedna.backend.submission.dto.SubmissionSummaryResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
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
public class SubmissionController {

    private final SubmissionService submissionService;

    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping("/submissions/run")
    public ResponseEntity<RunCodeResponse> runCode(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RunCodeRequest request) {
        return ResponseEntity.ok(submissionService.runCode(principal, request));
    }

    @PostMapping("/submissions")
    public ResponseEntity<SubmissionResponse> submitCode(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateSubmissionRequest request) {
        SubmissionResponse response = submissionService.submitCode(principal, request);
        HttpStatus status = response.status() == SubmissionStatus.EXECUTION_UNAVAILABLE
                ? HttpStatus.SERVICE_UNAVAILABLE
                : HttpStatus.ACCEPTED;
        return ResponseEntity.status(status).body(response);
    }

    @GetMapping("/submissions/{submissionId}")
    public ResponseEntity<SubmissionResponse> getSubmission(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID submissionId) {
        return ResponseEntity.ok(submissionService.getSubmission(principal, submissionId));
    }

    @GetMapping("/questions/{questionId}/submissions")
    public ResponseEntity<PageResponse<SubmissionSummaryResponse>> listSubmissions(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID questionId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
                submissionService.listSubmissionsForQuestion(principal, questionId, page, size));
    }
}

