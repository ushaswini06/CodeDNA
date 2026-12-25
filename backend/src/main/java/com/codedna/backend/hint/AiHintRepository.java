package com.codedna.backend.hint;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiHintRepository extends JpaRepository<AiHint, UUID> {

    Optional<AiHint> findByUserIdAndQuestionIdAndHintLevel(
            UUID userId, UUID questionId, int hintLevel);

    List<AiHint> findByUserIdAndQuestionIdOrderByHintLevelAsc(
            UUID userId, UUID questionId);

    List<AiHint> findByUserId(UUID userId);
}

