package com.codedna.backend.dna;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DnaSnapshotRepository extends JpaRepository<DnaSnapshot, UUID> {

    Optional<DnaSnapshot> findBySubmissionId(UUID submissionId);

    List<DnaSnapshot> findByUserIdAndCapturedAtAfterOrderByCapturedAtAsc(
            UUID userId, Instant after);

    List<DnaSnapshot> findByUserIdOrderByCapturedAtAsc(UUID userId);
}

