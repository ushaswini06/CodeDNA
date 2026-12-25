package com.codedna.backend.mistake;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodeReviewRepository extends JpaRepository<CodeReview, UUID> {

    List<CodeReview> findTop10ByUserIdAndQuestionIdOrderByCreatedAtDesc(
            UUID userId, UUID questionId);
}

