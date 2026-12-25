package com.codedna.backend.question;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository
        extends JpaRepository<Question, UUID>, JpaSpecificationExecutor<Question> {

    Optional<Question> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, UUID id);

    /**
     * Batch-loads topics for a page of question IDs in ONE query (prevents N+1!).
     */
    @Query("SELECT DISTINCT q FROM Question q LEFT JOIN FETCH q.topics WHERE q.id IN :ids")
    List<Question> findAllWithTopicsByIdIn(@Param("ids") Collection<UUID> ids);

    /**
     * Uses PostgreSQL's GIN-indexed search_vector plus safe case-insensitive title/slug
     * substring matching so partial terms like "palin" also match cleanly.
     */
    @Query(value = """
            SELECT id FROM questions
            WHERE search_vector @@ plainto_tsquery('english', :query)
               OR LOWER(title) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(slug)  LIKE LOWER(CONCAT('%', :query, '%'))
            """, nativeQuery = true)
    List<UUID> searchIds(@Param("query") String query);

    /**
     * Counts visible questions per topic in a single aggregated query.
     */
    @Query(value = """
            SELECT qt.topic_id AS topicId, COUNT(DISTINCT q.id) AS totalCount
            FROM question_topics qt
            JOIN questions q ON q.id = qt.question_id
            WHERE (:isAdmin = true OR q.is_published = true OR q.created_by_user_id = :userId)
            GROUP BY qt.topic_id
            """, nativeQuery = true)
    List<TopicCountProjection> countVisibleQuestionsByTopic(
            @Param("userId") UUID userId,
            @Param("isAdmin") boolean isAdmin);

    /**
     * Counts solved questions per topic for a specific user in a single query.
     */
    @Query(value = """
            SELECT qt.topic_id AS topicId, COUNT(DISTINCT q.id) AS totalCount
            FROM question_topics qt
            JOIN questions q ON q.id = qt.question_id
            JOIN user_question_progress uqp ON uqp.question_id = q.id
            WHERE uqp.user_id = :userId
              AND uqp.status = 'SOLVED'
              AND (:isAdmin = true OR q.is_published = true OR q.created_by_user_id = :userId)
            GROUP BY qt.topic_id
            """, nativeQuery = true)
    List<TopicCountProjection> countSolvedQuestionsByTopic(
            @Param("userId") UUID userId,
            @Param("isAdmin") boolean isAdmin);

    @Query(value = """
            SELECT COUNT(*) FROM questions q
            WHERE (:isAdmin = true OR q.is_published = true OR q.created_by_user_id = :userId)
            """, nativeQuery = true)
    long countVisibleQuestions(
            @Param("userId") UUID userId,
            @Param("isAdmin") boolean isAdmin);

    @Query(value = """
            SELECT COUNT(*) FROM questions q
            WHERE q.difficulty = :difficulty
              AND (:isAdmin = true OR q.is_published = true OR q.created_by_user_id = :userId)
            """, nativeQuery = true)
    long countVisibleByDifficulty(
            @Param("difficulty") String difficulty,
            @Param("userId") UUID userId,
            @Param("isAdmin") boolean isAdmin);

    interface TopicCountProjection {
        Long getTopicId();
        long getTotalCount();
    }
}

