package com.codedna.backend.engine;

import com.codedna.backend.aiclient.AiServiceException;
import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.dna.DnaService;
import com.codedna.backend.mistake.AiAnalysisService;
import com.codedna.backend.submission.Submission;
import com.codedna.backend.submission.SubmissionRepository;
import com.codedna.backend.submission.SubmissionStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Durable outbox worker for post-submission mistake analysis, clean-attempt mastery,
 * and DNA snapshot updates. Never modifies Judge0 submission verdicts.
 */
@Service
public class SubmissionPostProcessor {

    private static final Logger log = LoggerFactory.getLogger(SubmissionPostProcessor.class);
    private static final int MAX_ATTEMPTS = 5;
    private static final long BASE_BACKOFF_SECONDS = 30L;

    private final SubmissionOutboxRepository outboxRepository;
    private final SubmissionRepository submissionRepository;
    private final MasteryEngineService masteryEngineService;
    private final AiAnalysisService aiAnalysisService;
    private final DnaService dnaService;

    public SubmissionPostProcessor(
            SubmissionOutboxRepository outboxRepository,
            SubmissionRepository submissionRepository,
            MasteryEngineService masteryEngineService,
            AiAnalysisService aiAnalysisService,
            DnaService dnaService) {
        this.outboxRepository = outboxRepository;
        this.submissionRepository = submissionRepository;
        this.masteryEngineService = masteryEngineService;
        this.aiAnalysisService = aiAnalysisService;
        this.dnaService = dnaService;
    }

    @Async("aiBackgroundExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmissionCompleted(SubmissionCompletedEvent event) {
        processSubmissionOutbox(event.submissionId());
    }

    @Scheduled(fixedDelayString = "${codedna.engine.outbox-poll-ms:15000}")
    public void pollPendingOutbox() {
        Instant now = Instant.now();
        Instant staleBefore = now.minusSeconds(120);
        List<SubmissionOutboxEvent> ready = outboxRepository.findReadyEvents(
                now, staleBefore, PageRequest.of(0, 10));
        for (SubmissionOutboxEvent event : ready) {
            processSubmissionOutbox(event.getSubmissionId());
        }
    }

    @Transactional
    public void processSubmissionOutbox(UUID submissionId) {
        SubmissionOutboxEvent outbox = outboxRepository.findBySubmissionId(submissionId).orElse(null);
        if (outbox == null || "COMPLETED".equals(outbox.getStatus()) || "FAILED".equals(outbox.getStatus())) {
            return;
        }

        outbox.setStatus("PROCESSING");
        outboxRepository.save(outbox);

        try {
            Submission submission = submissionRepository.findById(submissionId).orElse(null);
            if (submission == null || !submission.getStatus().countsTowardProgress()) {
                outbox.setStatus("COMPLETED");
                outbox.setProcessedAt(Instant.now());
                outboxRepository.save(outbox);
                return;
            }

            if (submission.getStatus() == SubmissionStatus.ACCEPTED) {
                masteryEngineService.evaluateCleanAttempt(submission.getUserId(), submission);
            } else {
                UserPrincipal systemPrincipal = new UserPrincipal(
                        submission.getUserId(), "worker@codedna.local", Role.USER);
                aiAnalysisService.analyzeSubmissionMistake(systemPrincipal, submission.getId());
            }

            dnaService.upsertSnapshotForSubmission(submission.getUserId(), submission.getId());
            outbox.setStatus("COMPLETED");
            outbox.setLastError(null);
            outbox.setProcessedAt(Instant.now());
            outboxRepository.save(outbox);
        } catch (AiServiceException ex) {
            handleRetryOrFail(outbox, ex.getMessage());
        } catch (RuntimeException ex) {
            log.warn("Unexpected outbox error for submission {}: {}", submissionId, ex.getMessage());
            handleRetryOrFail(outbox, ex.getMessage());
        }
    }

    private void handleRetryOrFail(SubmissionOutboxEvent outbox, String errorMessage) {
        int attempts = outbox.getAttemptCount() + 1;
        outbox.setAttemptCount(attempts);
        outbox.setLastError(errorMessage != null && errorMessage.length() > 500
                ? errorMessage.substring(0, 500)
                : errorMessage);

        if (attempts >= MAX_ATTEMPTS) {
            outbox.setStatus("FAILED");
            // Still capture deterministic submission/progress DNA snapshot without assuming 0 AI mistakes
            dnaService.upsertSnapshotForSubmission(outbox.getUserId(), outbox.getSubmissionId());
        } else {
            long delaySeconds = BASE_BACKOFF_SECONDS * (1L << (attempts - 1));
            outbox.setStatus("PENDING");
            outbox.setNextAttemptAt(Instant.now().plusSeconds(delaySeconds));
        }
        outboxRepository.save(outbox);
    }
}

