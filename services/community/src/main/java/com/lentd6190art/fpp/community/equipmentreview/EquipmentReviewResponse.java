package com.lentd6190art.fpp.community.equipmentreview;

import java.time.Instant;
import java.util.UUID;

public record EquipmentReviewResponse(
        UUID id,
        UUID userId,
        UUID resourceId,
        Short rating,
        String comment,
        Instant createdAt
) {
}