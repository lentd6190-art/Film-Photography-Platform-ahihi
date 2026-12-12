package com.lentd6190art.fpp.community.discussion;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record CommentRequest(
        @NotBlank String content,
        UUID parentCommentId
) {
}