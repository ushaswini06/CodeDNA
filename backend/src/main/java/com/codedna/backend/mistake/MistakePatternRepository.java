package com.codedna.backend.mistake;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MistakePatternRepository extends JpaRepository<MistakePattern, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM MistakePattern p
            WHERE p.userId = :userId
              AND p.mistakeTypeId = :mistakeTypeId
              AND ((:topicId IS NULL AND p.topicId IS NULL) OR p.topicId = :topicId)
            """)
    Optional<MistakePattern> findByUserAndTypeAndTopicForUpdate(
            @Param("userId") UUID userId,
            @Param("mistakeTypeId") Long mistakeTypeId,
            @Param("topicId") Long topicId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM MistakePattern p
            WHERE p.userId = :userId
              AND p.status <> 'MASTERED'
            ORDER BY p.lastSeenAt ASC
            """)
    List<MistakePattern> findActivePatternsForUpdate(@Param("userId") UUID userId);

    List<MistakePattern> findByUserIdOrderByOccurrenceCountDescLastSeenAtDesc(UUID userId);

    Optional<MistakePattern> findByIdAndUserId(UUID id, UUID userId);
}

