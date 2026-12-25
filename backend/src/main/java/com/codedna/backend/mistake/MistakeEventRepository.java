package com.codedna.backend.mistake;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MistakeEventRepository extends JpaRepository<MistakeEvent, UUID> {

    Optional<MistakeEvent> findBySubmissionIdAndUserId(UUID submissionId, UUID userId);

    List<MistakeEvent> findByUserId(UUID userId);

    @Query("""
            SELECT e FROM MistakeEvent e
            LEFT JOIN Topic t ON t.id = e.topicId
            JOIN MistakeType mt ON mt.id = e.mistakeTypeId
            WHERE e.userId = :userId
              AND (:topicSlug IS NULL OR t.slug = :topicSlug)
              AND (:mistakeCode IS NULL OR mt.code = :mistakeCode)
            ORDER BY e.createdAt DESC
            """)
    Page<MistakeEvent> findHistoryForUser(
            @Param("userId") UUID userId,
            @Param("topicSlug") String topicSlug,
            @Param("mistakeCode") String mistakeCode,
            Pageable pageable);
}

