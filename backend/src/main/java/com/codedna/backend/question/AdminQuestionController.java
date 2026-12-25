package com.codedna.backend.question;

import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.question.dto.AdminTestCaseResponse;
import com.codedna.backend.question.dto.CreateQuestionRequest;
import com.codedna.backend.question.dto.QuestionDetailResponse;
import com.codedna.backend.question.dto.UpdateQuestionRequest;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/questions")
@PreAuthorize("hasRole('ADMIN')")
public class AdminQuestionController {

    private final QuestionService questionService;

    public AdminQuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping
    public ResponseEntity<QuestionDetailResponse> createQuestion(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody CreateQuestionRequest request) {

        QuestionDetailResponse response =
                questionService.createQuestion(admin, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{questionId}")
    public ResponseEntity<QuestionDetailResponse> updateQuestion(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable UUID questionId,
            @Valid @RequestBody UpdateQuestionRequest request) {

        return ResponseEntity.ok(
                questionService.updateQuestion(admin, questionId, request));
    }

    @DeleteMapping("/{questionId}")
    public ResponseEntity<Void> deleteQuestion(
            @PathVariable UUID questionId) {

        questionService.deleteQuestion(questionId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{questionId}/test-cases")
    public ResponseEntity<List<AdminTestCaseResponse>> getAllTestCases(
            @PathVariable UUID questionId) {

        return ResponseEntity.ok(
                questionService.getAllTestCasesForAdmin(questionId));
    }
}
