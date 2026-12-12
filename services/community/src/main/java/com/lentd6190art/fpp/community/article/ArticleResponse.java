package com.lentd6190art.fpp.community.article;

import com.lentd6190art.fpp.community.common.enums.ContentStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ArticleResponse(
        UUID id,
        UUID authorId,
        UUID categoryId,
        String categoryName,
        String title,
        String description,
        String content,
        ContentStatus status,
        Instant publishedAt,
        List<String> images,
        List<TagResponse> tags,
        Instant createdAt,
        Instant updatedAt
) {
    public record TagResponse(UUID id, String name) {
    }
}