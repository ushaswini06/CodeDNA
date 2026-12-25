package com.codedna.backend.question;

import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.question.dto.TopicResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authenticated endpoint for listing canonical DSA topics with visible and solved counts.
 */
@RestController
@RequestMapping("/api/v1/topics")
public class TopicController {

    private final QuestionService questionService;

    public TopicController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @GetMapping
    public ResponseEntity<List<TopicResponse>> listTopics(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(questionService.listTopics(principal));
    }
}

