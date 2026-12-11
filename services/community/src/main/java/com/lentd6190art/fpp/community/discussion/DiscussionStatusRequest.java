package com.lentd6190art.fpp.community.discussion;

import jakarta.validation.constraints.NotNull;

public record DiscussionStatusRequest(
        @NotNull DiscussionStatus status
) {
}