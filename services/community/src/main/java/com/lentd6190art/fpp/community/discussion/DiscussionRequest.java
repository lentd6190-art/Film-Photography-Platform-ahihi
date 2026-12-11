package com.lentd6190art.fpp.community.discussion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record DiscussionRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank String content,
        UUID categoryId
) {
}