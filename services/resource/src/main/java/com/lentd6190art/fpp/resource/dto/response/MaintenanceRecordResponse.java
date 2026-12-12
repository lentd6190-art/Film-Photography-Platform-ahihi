
package com.lentd6190art.fpp.resource.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record MaintenanceRecordResponse(
        UUID id,
        UUID equipmentId,
        UUID creativeSpaceId,
        String maintenanceType,
        String description,
        OffsetDateTime scheduledAt,
        OffsetDateTime scheduledEndAt,
        OffsetDateTime completedAt,
        String status,
        String reason,
        BigDecimal cost,
        OffsetDateTime createdAt
) {
}
