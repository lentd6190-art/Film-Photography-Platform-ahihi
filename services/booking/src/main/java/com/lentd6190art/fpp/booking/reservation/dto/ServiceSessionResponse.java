package com.lentd6190art.fpp.booking.reservation.dto;

import com.lentd6190art.fpp.booking.reservation.SessionStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ServiceSessionResponse(
        UUID id,
        UUID reservationId,
        String bookingReference,
        UUID providerId,
        SessionStatus status,
        Instant sessionStart,
        Instant sessionEnd,
        Integer actualDurationMinutes,
        String notes,
        BigDecimal reservationTotalAmount,
        List<SessionResourceResponse> resources,
        List<SessionAdditionalServiceResponse> additionalServices,
        Instant createdAt
) {
}
