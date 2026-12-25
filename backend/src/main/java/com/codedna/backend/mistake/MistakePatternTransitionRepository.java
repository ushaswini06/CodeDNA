package com.codedna.backend.mistake;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MistakePatternTransitionRepository
        extends JpaRepository<MistakePatternTransition, UUID> {

    List<MistakePatternTransition> findByPatternIdOrderByCreatedAtDesc(UUID patternId);
}

