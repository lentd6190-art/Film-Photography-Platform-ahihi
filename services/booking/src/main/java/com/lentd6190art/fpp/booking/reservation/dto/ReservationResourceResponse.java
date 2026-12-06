
package com.lentd6190art.fpp.booking.reservation.dto;

import com.lentd6190art.fpp.booking.reservation.ResourceType;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Response representation of a resource included in a reservation.
 *
 * The unit price represents the price snapshot recorded
 * when the reservation was created.
 */
public record ReservationResourceResponse(

        UUID id,

        UUID resourceId,

        ResourceType resourceType,

        Integer quantity,

        BigDecimal unitPrice,

        BigDecimal subtotal

) {
}
