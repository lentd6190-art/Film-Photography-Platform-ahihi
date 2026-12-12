package com.lentd6190art.fpp.community.tutorial;

import com.lentd6190art.fpp.community.common.enums.ContentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TutorialStatusRequest(
        @NotNull ContentStatus status,
        @Size(max = 1000) String reason
) {
}