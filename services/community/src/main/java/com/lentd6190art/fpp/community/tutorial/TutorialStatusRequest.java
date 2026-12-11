package com.lentd6190art.fpp.community.tutorial;

import com.lentd6190art.fpp.community.common.enums.ContentStatus;
import jakarta.validation.constraints.NotNull;

public record TutorialStatusRequest(
        @NotNull ContentStatus status
) {
}