package com.codedna.backend.mistake;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MistakePatternCleanQuestionRepository
        extends JpaRepository<MistakePatternCleanQuestion, MistakePatternCleanQuestion.Key> {

    long countByIdPatternId(UUID patternId);

    @Modifying
    @Query("DELETE FROM MistakePatternCleanQuestion c WHERE c.id.patternId = :patternId")
    void deleteByPatternId(@Param("patternId") UUID patternId);
}

