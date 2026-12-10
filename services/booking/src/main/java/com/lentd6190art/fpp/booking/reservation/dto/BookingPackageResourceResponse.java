package com.lentd6190art.fpp.booking.reservation.dto;

import com.lentd6190art.fpp.booking.reservation.ResourceType;

import java.util.UUID;

public record BookingPackageResourceResponse(
        UUID resourceId,
        ResourceType resourceType,
        Integer quantity,
        Boolean required
) {
}