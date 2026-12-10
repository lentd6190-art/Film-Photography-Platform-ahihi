package com.lentd6190art.fpp.resource.dto.response;

import com.lentd6190art.fpp.resource.model.enums.ResourceType;

import java.util.UUID;

public record BookingPackageResourceResponse(
        UUID resourceId,
        ResourceType resourceType,
        Integer quantity,
        Boolean required
) {
}
