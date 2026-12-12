package com.lentd6190art.fpp.booking.reservation.dto;

import java.time.Instant;
import java.util.UUID;

public record SessionResourceResponse(
        UUID id,
        UUID allocationId,
        UUID resourceId,
        String resourceType,
        Integer quantity,
        String usageNotes,
        Instant createdAt
) {
}
