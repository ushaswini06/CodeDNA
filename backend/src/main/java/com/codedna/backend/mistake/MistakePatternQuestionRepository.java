package com.codedna.backend.mistake;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MistakePatternQuestionRepository
        extends JpaRepository<MistakePatternQuestion, MistakePatternQuestion.Key> {

    long countByIdPatternId(UUID patternId);
}

