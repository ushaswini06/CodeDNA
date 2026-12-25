package com.codedna.backend.aiassist;

import com.codedna.backend.aiassist.dto.AiAssistDtos.EvaluateSolutionRequest;
import com.codedna.backend.aiassist.dto.AiAssistDtos.EvaluateSolutionResponse;
import com.codedna.backend.aiassist.dto.AiAssistDtos.SimulateRunRequest;
import com.codedna.backend.aiassist.dto.AiAssistDtos.SimulateRunResponse;
import com.codedna.backend.auth.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
public class AiCodeAssistanceController {

    private final AiCodeAssistanceService aiCodeAssistanceService;

    public AiCodeAssistanceController(AiCodeAssistanceService aiCodeAssistanceService) {
        this.aiCodeAssistanceService = aiCodeAssistanceService;
    }

    @PostMapping("/simulate-run")
    public ResponseEntity<SimulateRunResponse> simulateRun(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SimulateRunRequest request) {
        return ResponseEntity.ok(aiCodeAssistanceService.simulateRun(principal, request));
    }

    @PostMapping("/evaluate")
    public ResponseEntity<EvaluateSolutionResponse> evaluateSolution(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody EvaluateSolutionRequest request) {
        return ResponseEntity.ok(aiCodeAssistanceService.evaluateAndSubmit(principal, request));
    }
}

