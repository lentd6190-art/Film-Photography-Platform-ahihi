package com.lentd6190art.fpp.booking.reservation;

import java.time.Instant;
import java.util.UUID;

public record ReservationAllocationResponse(
        UUID id,
        UUID reservationId,
        UUID reservationResourceId,
        UUID resourceId,
        ResourceType resourceType,
        Integer quantity,
        Instant startTime,
        Instant endTime,
        AllocationStatus status,
        Instant allocatedAt,
        Instant releasedAt
) {
    public static ReservationAllocationResponse from(
            ResourceAllocation allocation
    ) {
        return new ReservationAllocationResponse(
                allocation.getId(),
                allocation.getReservationId(),
                allocation.getReservationResource().getId(),
                allocation.getResourceId(),
                allocation.getResourceType(),
                allocation.getQuantity(),
                allocation.getStartTime(),
                allocation.getEndTime(),
                allocation.getStatus(),
                allocation.getAllocatedAt(),
                allocation.getReleasedAt()
        );
    }
}