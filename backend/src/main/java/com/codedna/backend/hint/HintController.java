package com.codedna.backend.hint;

import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.hint.dto.HintDtos.HintResponse;
import com.codedna.backend.hint.dto.HintDtos.RequestHintPayload;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai/hints")
public class HintController {

    private final HintService hintService;

    public HintController(HintService hintService) {
        this.hintService = hintService;
    }

    @PostMapping
    public ResponseEntity<HintResponse> requestHint(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RequestHintPayload payload) {
        return ResponseEntity.ok(hintService.requestHint(principal, payload));
    }

    @GetMapping
    public ResponseEntity<List<HintResponse>> listHints(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam UUID questionId) {
        return ResponseEntity.ok(hintService.listUnlockedHints(principal, questionId));
    }
}

