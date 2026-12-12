package com.lentd6190art.fpp.booking.reservation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Request payload for creating an individual-resource or package reservation.
 * Exactly one of servicePackageId or a non-empty resources list is accepted.
 */
public record ReservationCreateRequest(

        @NotNull(message = "Start time is required")
        Instant startTime,

        @NotNull(message = "End time is required")
        Instant endTime,

        @Size(max = 2000, message = "Notes must not exceed 2000 characters")
        String notes,

        @Valid
        List<ReservationResourceRequest> resources,

        UUID servicePackageId

) {
    // Backward compatibility for existing individual-resource callers and tests.
    public ReservationCreateRequest(
            Instant startTime,
            Instant endTime,
            String notes,
            List<ReservationResourceRequest> resources) {
        this(startTime, endTime, notes, resources, null);
    }
}