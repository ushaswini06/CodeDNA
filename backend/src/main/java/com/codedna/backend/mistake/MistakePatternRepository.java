package com.codedna.backend.mistake;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MistakePatternRepository extends JpaRepository<MistakePattern, UUID> {

    @Query("""
            SELECT p FROM MistakePattern p
            WHERE p.userId = :userId
              AND p.mistakeTypeId = :mistakeTypeId
              AND ((:topicId IS NULL AND p.topicId IS NULL) OR p.topicId = :topicId)
            """)
    Optional<MistakePattern> findByUserAndTypeAndTopic(
            @Param("userId") UUID userId,
            @Param("mistakeTypeId") Long mistakeTypeId,
            @Param("topicId") Long topicId);

    List<MistakePattern> findByUserIdOrderByOccurrenceCountDescLastSeenAtDesc(UUID userId);
}

