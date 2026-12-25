package com.codedna.backend.dna;

import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.dna.DnaService.DnaProfileResponse;
import com.codedna.backend.dna.DnaService.DnaSnapshotResponse;
import com.codedna.backend.dna.DnaService.RecommendationResult;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DnaController {

    private final DnaService dnaService;

    public DnaController(DnaService dnaService) {
        this.dnaService = dnaService;
    }

    @GetMapping("/dna/profile")
    public ResponseEntity<DnaProfileResponse> getProfile(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(dnaService.getDnaProfile(principal));
    }

    @GetMapping("/dna/history")
    public ResponseEntity<List<DnaSnapshotResponse>> getHistory(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "30d") String range) {
        return ResponseEntity.ok(dnaService.getHistory(principal, range));
    }

    @PostMapping("/ai/recommendations")
    public ResponseEntity<RecommendationResult> recommendPractice(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(dnaService.getRecommendations(principal));
    }
}

