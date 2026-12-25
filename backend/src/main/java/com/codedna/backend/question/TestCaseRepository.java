package com.codedna.backend.question;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TestCaseRepository extends JpaRepository<TestCase, UUID> {

    /**
     * Candidate-safe query: hidden test cases NEVER leave PostgreSQL through this method.
     */
    List<TestCase> findByQuestionIdAndHiddenFalseOrderByOrderIndexAsc(UUID questionId);

    /**
     * Admin / internal Judge0 query: returns ALL test cases including hidden ones.
     */
    List<TestCase> findByQuestionIdOrderByOrderIndexAsc(UUID questionId);

    void deleteByQuestionId(UUID questionId);
}

