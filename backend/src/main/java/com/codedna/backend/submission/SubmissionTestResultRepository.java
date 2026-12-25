package com.codedna.backend.submission;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionTestResultRepository extends JpaRepository<SubmissionTestResult, UUID> {

    List<SubmissionTestResult> findBySubmissionIdOrderByOrderIndexAsc(UUID submissionId);
}

