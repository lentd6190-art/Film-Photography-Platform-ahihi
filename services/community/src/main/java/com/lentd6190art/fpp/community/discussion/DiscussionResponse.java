package com.lentd6190art.fpp.community.discussion;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DiscussionResponse(
        UUID id,
        UUID userId,
        UUID categoryId,
        String categoryName,
        String title,
        String content,
        DiscussionStatus status,
        Instant createdAt,
        Instant updatedAt,
        List<UUID> tagIds
) {
}