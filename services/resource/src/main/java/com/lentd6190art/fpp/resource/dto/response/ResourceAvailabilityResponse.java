
package com.lentd6190art.fpp.resource.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ResourceAvailabilityResponse(
        UUID id,
        UUID creativeSpaceId,
        UUID equipmentId,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        String status,
        String notes,
        OffsetDateTime createdAt
) {
}
