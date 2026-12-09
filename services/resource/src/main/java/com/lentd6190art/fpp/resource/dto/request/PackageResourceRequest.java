package com.lentd6190art.fpp.resource.dto.request;

import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record PackageResourceRequest(
        @NotNull ResourceType resourceType,
        @NotNull UUID resourceId,
        @NotNull @Positive Integer quantity,
        Boolean required
) {
}
