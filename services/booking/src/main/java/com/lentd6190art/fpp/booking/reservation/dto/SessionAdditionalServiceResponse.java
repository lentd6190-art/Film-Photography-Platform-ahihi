package com.lentd6190art.fpp.booking.reservation.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SessionAdditionalServiceResponse(
        UUID id,
        String serviceName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal,
        String notes,
        Instant createdAt
) {
}
