package com.codedna.backend.question;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "user_question_bookmarks")
public class UserQuestionBookmark {

    @EmbeddedId
    private UserQuestionKey id;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public UserQuestionBookmark() {
    }

    public UserQuestionBookmark(UserQuestionKey id) {
        this.id = id;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public UserQuestionKey getId() {
        return id;
    }

    public void setId(UserQuestionKey id) {
        this.id = id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

