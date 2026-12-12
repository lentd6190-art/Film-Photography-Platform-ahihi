package com.lentd6190art.fpp.community.tutorial;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record TutorialRequest(
        @NotBlank
        @Size(max = 250)
        String title,
        String description,
        @NotBlank
        String content,
        UUID categoryId,
        List<UUID> tagIds,
        List<@NotBlank String> images,
        TutorialContentType contentType
) {
}