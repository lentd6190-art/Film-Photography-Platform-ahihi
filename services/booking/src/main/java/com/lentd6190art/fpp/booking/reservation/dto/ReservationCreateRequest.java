
package com.lentd6190art.fpp.booking.reservation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * Request payload for creating a reservation.
 *
 * Photographer identity, reservation status and total amount
 * are managed by the Booking Service.
 */
public record ReservationCreateRequest(

        @NotNull(message = "Start time is required") Instant startTime,

        @NotNull(message = "End time is required") Instant endTime,

        @Size(max = 2000, message = "Notes must not exceed 2000 characters") String notes,

        @NotEmpty(message = "At least one resource is required") @Valid List<ReservationResourceRequest> resources

) {
}
