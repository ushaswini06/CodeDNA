package com.codedna.backend.question.dto;

import com.codedna.backend.question.Topic;

public record TopicTagResponse(
        Long id,
        String name,
        String slug
) {
    public static TopicTagResponse from(Topic topic) {
        return new TopicTagResponse(topic.getId(), topic.getName(), topic.getSlug());
    }
}

