package com.codedna.backend.mistake;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MistakeEventRepository extends JpaRepository<MistakeEvent, UUID> {

    Optional<MistakeEvent> findBySubmissionIdAndUserId(UUID submissionId, UUID userId);
}

