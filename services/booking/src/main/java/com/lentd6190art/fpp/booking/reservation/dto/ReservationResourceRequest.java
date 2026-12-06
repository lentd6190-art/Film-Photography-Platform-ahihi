
package com.lentd6190art.fpp.booking.reservation.dto;

import com.lentd6190art.fpp.booking.reservation.ResourceType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

/**
 * Represents a resource requested when creating or updating a reservation.
 *
 * The client provides the resource identity, type and quantity.
 * Unit price is retrieved from the Resource Service, never trusted
 * from the client.
 */
public record ReservationResourceRequest(

        @NotNull(message = "Resource ID is required") UUID resourceId,

        @NotNull(message = "Resource type is required") ResourceType resourceType,

        @NotNull(message = "Resource quantity is required") @Positive(message = "Resource quantity must be greater than zero") Integer quantity

) {
}
