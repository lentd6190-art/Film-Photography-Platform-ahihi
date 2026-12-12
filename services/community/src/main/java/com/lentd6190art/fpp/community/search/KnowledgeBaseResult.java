package com.lentd6190art.fpp.community.search;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record KnowledgeBaseResult(
        UUID id,
        String contentType,
        String title,
        String description,
        String content,
        UUID authorId,
        UUID categoryId,
        String categoryName,
        List<String> tags,
        Instant createdAt,
        Instant updatedAt,
        Short rating
) {
}