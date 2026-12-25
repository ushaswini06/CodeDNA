package com.codedna.backend.mistake;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "mistake_pattern_questions")
public class MistakePatternQuestion {

    @EmbeddedId
    private Key id;

    public MistakePatternQuestion() {
    }

    public MistakePatternQuestion(UUID patternId, UUID questionId) {
        this.id = new Key(patternId, questionId);
    }

    public Key getId() {
        return id;
    }

    @Embeddable
    public record Key(
            @Column(name = "pattern_id") UUID patternId,
            @Column(name = "question_id") UUID questionId
    ) implements Serializable {
    }
}

