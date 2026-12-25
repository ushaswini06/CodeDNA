package com.codedna.backend.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codedna.backend.aiclient.AiServiceException;
import com.codedna.backend.dna.DnaService;
import com.codedna.backend.mistake.AiAnalysisService;
import com.codedna.backend.submission.Submission;
import com.codedna.backend.submission.SubmissionRepository;
import com.codedna.backend.submission.SubmissionStatus;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SubmissionPostProcessorTest {

    @Mock
    private SubmissionOutboxRepository outboxRepository;
    @Mock
    private SubmissionRepository submissionRepository;
    @Mock
    private MasteryEngineService masteryEngineService;
    @Mock
    private AiAnalysisService aiAnalysisService;
    @Mock
    private DnaService dnaService;

    private SubmissionPostProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new SubmissionPostProcessor(
                outboxRepository, submissionRepository, masteryEngineService, aiAnalysisService, dnaService);
    }

    @Test
    void skipsAlreadyCompletedOutboxEvent() {
        UUID subId = UUID.randomUUID();
        SubmissionOutboxEvent done = new SubmissionOutboxEvent();
        done.setId(UUID.randomUUID());
        done.setSubmissionId(subId);
        done.setStatus("COMPLETED");

        when(outboxRepository.findBySubmissionId(subId)).thenReturn(Optional.of(done));

        processor.processSubmissionOutbox(subId);

        verify(submissionRepository, never()).findById(any());
        verify(aiAnalysisService, never()).analyzeSubmissionMistake(any(), any());
    }

    @Test
    void retriesWithBackoffWhenAiServiceUnavailable() {
        UUID subId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        SubmissionOutboxEvent outbox = new SubmissionOutboxEvent();
        outbox.setId(UUID.randomUUID());
        outbox.setSubmissionId(subId);
        outbox.setUserId(userId);
        outbox.setStatus("PENDING");
        outbox.setAttemptCount(0);

        Submission sub = new Submission();
        sub.setId(subId);
        sub.setUserId(userId);
        sub.setStatus(SubmissionStatus.WRONG_ANSWER);

        when(outboxRepository.findBySubmissionId(subId)).thenReturn(Optional.of(outbox));
        when(submissionRepository.findById(subId)).thenReturn(Optional.of(sub));
        when(aiAnalysisService.analyzeSubmissionMistake(any(), any()))
                .thenThrow(new AiServiceException("Gemini unavailable"));

        processor.processSubmissionOutbox(subId);

        assertThat(outbox.getStatus()).isEqualTo("PENDING");
        assertThat(outbox.getAttemptCount()).isEqualTo(1);
        assertThat(outbox.getLastError()).contains("Gemini unavailable");
        verify(dnaService, never()).upsertSnapshotForSubmission(any(), any());
    }

    @Test
    void marksFailedAfterMaxAttemptsAndStillCapturesDeterministicSnapshot() {
        UUID subId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        SubmissionOutboxEvent outbox = new SubmissionOutboxEvent();
        outbox.setId(UUID.randomUUID());
        outbox.setSubmissionId(subId);
        outbox.setUserId(userId);
        outbox.setStatus("PENDING");
        outbox.setAttemptCount(4);

        Submission sub = new Submission();
        sub.setId(subId);
        sub.setUserId(userId);
        sub.setStatus(SubmissionStatus.WRONG_ANSWER);

        when(outboxRepository.findBySubmissionId(subId)).thenReturn(Optional.of(outbox));
        when(submissionRepository.findById(subId)).thenReturn(Optional.of(sub));
        when(aiAnalysisService.analyzeSubmissionMistake(any(), any()))
                .thenThrow(new AiServiceException("Gemini down"));

        processor.processSubmissionOutbox(subId);

        assertThat(outbox.getStatus()).isEqualTo("FAILED");
        assertThat(outbox.getAttemptCount()).isEqualTo(5);
        verify(dnaService).upsertSnapshotForSubmission(userId, subId);
    }
}

