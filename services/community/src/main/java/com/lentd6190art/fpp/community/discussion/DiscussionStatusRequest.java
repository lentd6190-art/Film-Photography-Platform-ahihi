package com.lentd6190art.fpp.community.discussion;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DiscussionStatusRequest(
        @NotNull DiscussionStatus status,
        @Size(max = 1000) String reason
) {
    public DiscussionStatusRequest(DiscussionStatus status) {
        this(status, null);
    }
}