package com.codedna.backend.question;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    List<Topic> findAllByOrderByDifficultyOrderAscNameAsc();

    Optional<Topic> findBySlug(String slug);

    List<Topic> findBySlugIn(Set<String> slugs);
}

