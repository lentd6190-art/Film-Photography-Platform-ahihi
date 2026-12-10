package com.lentd6190art.fpp.resource.dto.response;

import com.lentd6190art.fpp.resource.model.enums.ResourceType;

import java.util.UUID;

public record PackageResourceResponse(
        UUID id,
        ResourceType resourceType,
        UUID resourceId,
        Integer quantity,
        Boolean required
) {
}
