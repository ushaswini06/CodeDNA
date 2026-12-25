package com.codedna.backend.submission;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionRepository extends JpaRepository<Submission, UUID> {

    Optional<Submission> findByIdAndUserId(UUID id, UUID userId);

    Page<Submission> findByUserIdAndQuestionIdOrderBySubmittedAtDesc(
            UUID userId, UUID questionId, Pageable pageable);

    List<Submission> findByUserIdOrderBySubmittedAtAsc(UUID userId);
}

