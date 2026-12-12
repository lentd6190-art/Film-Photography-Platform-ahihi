package com.lentd6190art.fpp.community.discussion;

import java.time.Instant;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        UUID discussionId,
        UUID userId,
        UUID parentCommentId,
        String content,
        Instant createdAt
) {
}