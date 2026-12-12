package com.lentd6190art.fpp.booking.reservation.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record BookingServicePackageResponse(
        UUID id,
        UUID providerId,
        String name,
        BigDecimal basePrice,
        Integer durationMinutes,
        List<BookingPackageResourceResponse> resources
) {
}
