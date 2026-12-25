package com.codedna.backend.question;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/**
 * Type-safe, parameterized JPA Specifications for safe dynamic question filtering.
 * Zero string concatenation of user inputs — completely immune to SQL injection.
 */
public final class QuestionSpecifications {

    private QuestionSpecifications() {
    }

    public static Specification<Question> buildFilter(
            UUID currentUserId,
            boolean isAdmin,
            Difficulty difficulty,
            String topicSlug,
            ProgressStatus status,
            QuestionSource source,
            Boolean bookmarked,
            List<UUID> searchMatchingIds) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Visibility guard: non-admins see published questions OR their own private AI questions.
            if (!isAdmin) {
                predicates.add(cb.or(
                        cb.isTrue(root.get("published")),
                        cb.equal(root.get("createdByUserId"), currentUserId)));
            }

            if (difficulty != null) {
                predicates.add(cb.equal(root.get("difficulty"), difficulty));
            }

            if (source != null) {
                predicates.add(cb.equal(root.get("source"), source));
            }

            if (topicSlug != null && !topicSlug.isBlank()) {
                query.distinct(true);
                Join<Question, Topic> topicJoin = root.join("topics");
                predicates.add(cb.equal(topicJoin.get("slug"), topicSlug.trim().toLowerCase()));
            }

            if (searchMatchingIds != null) {
                if (searchMatchingIds.isEmpty()) {
                    return cb.disjunction(); // Match nothing cleanly.
                }
                predicates.add(root.get("id").in(searchMatchingIds));
            }

            if (Boolean.TRUE.equals(bookmarked)) {
                Subquery<UUID> bmSub = query.subquery(UUID.class);
                Root<UserQuestionBookmark> bmRoot = bmSub.from(UserQuestionBookmark.class);
                bmSub.select(bmRoot.get("id").get("questionId"))
                        .where(
                                cb.equal(bmRoot.get("id").get("userId"), currentUserId),
                                cb.equal(bmRoot.get("id").get("questionId"), root.get("id")));
                predicates.add(cb.exists(bmSub));
            } else if (Boolean.FALSE.equals(bookmarked)) {
                Subquery<UUID> bmSub = query.subquery(UUID.class);
                Root<UserQuestionBookmark> bmRoot = bmSub.from(UserQuestionBookmark.class);
                bmSub.select(bmRoot.get("id").get("questionId"))
                        .where(
                                cb.equal(bmRoot.get("id").get("userId"), currentUserId),
                                cb.equal(bmRoot.get("id").get("questionId"), root.get("id")));
                predicates.add(cb.not(cb.exists(bmSub)));
            }

            if (status != null) {
                if (status == ProgressStatus.UNSOLVED) {
                    // Missing progress rows are treated as UNSOLVED!
                    Subquery<UUID> progSub = query.subquery(UUID.class);
                    Root<UserQuestionProgress> progRoot = progSub.from(UserQuestionProgress.class);
                    progSub.select(progRoot.get("id").get("questionId"))
                            .where(
                                    cb.equal(progRoot.get("id").get("userId"), currentUserId),
                                    cb.equal(progRoot.get("id").get("questionId"), root.get("id")),
                                    progRoot.get("status").in(
                                            ProgressStatus.ATTEMPTED, ProgressStatus.SOLVED));
                    predicates.add(cb.not(cb.exists(progSub)));
                } else {
                    Subquery<UUID> progSub = query.subquery(UUID.class);
                    Root<UserQuestionProgress> progRoot = progSub.from(UserQuestionProgress.class);
                    progSub.select(progRoot.get("id").get("questionId"))
                            .where(
                                    cb.equal(progRoot.get("id").get("userId"), currentUserId),
                                    cb.equal(progRoot.get("id").get("questionId"), root.get("id")),
                                    cb.equal(progRoot.get("status"), status));
                    predicates.add(cb.exists(progSub));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}

