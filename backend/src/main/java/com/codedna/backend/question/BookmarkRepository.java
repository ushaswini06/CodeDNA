package com.codedna.backend.question;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookmarkRepository extends JpaRepository<UserQuestionBookmark, UserQuestionKey> {

    @Query("""
            SELECT b.id.questionId FROM UserQuestionBookmark b
            WHERE b.id.userId = :userId AND b.id.questionId IN :questionIds
            """)
    List<UUID> findBookmarkedQuestionIds(
            @Param("userId") UUID userId,
            @Param("questionIds") Collection<UUID> questionIds);

    @Query(value = """
            SELECT COUNT(*) FROM user_question_bookmarks b
            JOIN questions q ON q.id = b.question_id
            WHERE b.user_id = :userId
              AND (:isAdmin = true OR q.is_published = true OR q.created_by_user_id = :userId)
            """, nativeQuery = true)
    long countVisibleBookmarks(
            @Param("userId") UUID userId,
            @Param("isAdmin") boolean isAdmin);
}

