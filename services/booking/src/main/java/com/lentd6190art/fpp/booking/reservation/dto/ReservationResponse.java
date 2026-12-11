
package com.lentd6190art.fpp.booking.reservation.dto;

import com.lentd6190art.fpp.booking.reservation.ReservationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Response representation of a reservation, including its booking reference,
 * optional service package snapshot and selected resources.
 */
public record ReservationResponse(

                UUID id,

                UUID photographerId,

                ReservationStatus status,

                Instant startTime,

                Instant endTime,

                BigDecimal totalAmount,

                String notes,

                List<ReservationResourceResponse> resources,

                Instant createdAt,

                Instant updatedAt,

                UUID servicePackageId,

                String servicePackageName,

                BigDecimal servicePackagePrice,

                String bookingReference

) {
        // Backward compatibility for callers using the previous full constructor.
        public ReservationResponse(
                        UUID id,
                        UUID photographerId,
                        ReservationStatus status,
                        Instant startTime,
                        Instant endTime,
                        BigDecimal totalAmount,
                        String notes,
                        List<ReservationResourceResponse> resources,
                        Instant createdAt,
                        Instant updatedAt,
                        UUID servicePackageId,
                        String servicePackageName,
                        BigDecimal servicePackagePrice) {

                this(
                                id,
                                photographerId,
                                status,
                                startTime,
                                endTime,
                                totalAmount,
                                notes,
                                resources,
                                createdAt,
                                updatedAt,
                                servicePackageId,
                                servicePackageName,
                                servicePackagePrice,
                                null);
        }

        // Backward compatibility for existing callers using the original constructor.
        public ReservationResponse(
                        UUID id,
                        UUID photographerId,
                        ReservationStatus status,
                        Instant startTime,
                        Instant endTime,
                        BigDecimal totalAmount,
                        String notes,
                        List<ReservationResourceResponse> resources,
                        Instant createdAt,
                        Instant updatedAt) {

                this(
                                id,
                                photographerId,
                                status,
                                startTime,
                                endTime,
                                totalAmount,
                                notes,
                                resources,
                                createdAt,
                                updatedAt,
                                null,
                                null,
                                null,
                                null);
        }
}
