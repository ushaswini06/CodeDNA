package com.codedna.backend.engine;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubmissionOutboxRepository extends JpaRepository<SubmissionOutboxEvent, UUID> {

    Optional<SubmissionOutboxEvent> findBySubmissionId(UUID submissionId);

    @Query("""
            SELECT e FROM SubmissionOutboxEvent e
            WHERE (e.status = 'PENDING' AND e.nextAttemptAt <= :now)
               OR (e.status = 'PROCESSING' AND e.nextAttemptAt <= :staleBefore)
            ORDER BY e.createdAt ASC
            """)
    List<SubmissionOutboxEvent> findReadyEvents(
            @Param("now") Instant now,
            @Param("staleBefore") Instant staleBefore,
            Pageable pageable);
}

