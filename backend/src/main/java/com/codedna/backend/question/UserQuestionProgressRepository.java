package com.codedna.backend.question;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserQuestionProgressRepository
        extends JpaRepository<UserQuestionProgress, UserQuestionKey> {

    List<UserQuestionProgress> findByIdUserIdAndIdQuestionIdIn(
            UUID userId, Collection<UUID> questionIds);

    @Query(value = """
            SELECT COUNT(*) FROM user_question_progress uqp
            JOIN questions q ON q.id = uqp.question_id
            WHERE uqp.user_id = :userId
              AND uqp.status = :status
              AND (:isAdmin = true OR q.is_published = true OR q.created_by_user_id = :userId)
            """, nativeQuery = true)
    long countVisibleByStatus(
            @Param("userId") UUID userId,
            @Param("status") String status,
            @Param("isAdmin") boolean isAdmin);

    @Query(value = """
            SELECT COUNT(*) FROM user_question_progress uqp
            JOIN questions q ON q.id = uqp.question_id
            WHERE uqp.user_id = :userId
              AND uqp.status = 'SOLVED'
              AND q.difficulty = :difficulty
              AND (:isAdmin = true OR q.is_published = true OR q.created_by_user_id = :userId)
            """, nativeQuery = true)
    long countVisibleSolvedByDifficulty(
            @Param("userId") UUID userId,
            @Param("difficulty") String difficulty,
            @Param("isAdmin") boolean isAdmin);
}

