
package com.lentd6190art.fpp.booking.reservation;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository
                extends JpaRepository<Reservation, UUID> {

        @EntityGraph(attributePaths = "resources")
        Optional<Reservation> findByIdAndPhotographerId(
                        UUID reservationId,
                        UUID photographerId);

        Page<Reservation> findAllByPhotographerId(
                        UUID photographerId,
                        Pageable pageable);

        @Query("""
                        SELECT CASE WHEN COUNT(r) > 0 THEN TRUE ELSE FALSE END
                        FROM Reservation r
                        JOIN r.resources rr
                        WHERE rr.resourceId = :resourceId
                          AND rr.resourceType = :resourceType
                          AND r.status <> :cancelledStatus
                          AND r.startTime < :endTime
                          AND r.endTime > :startTime
                          AND (:excludedReservationId IS NULL
                               OR r.id <> :excludedReservationId)
                        """)
        boolean existsConflict(
                        @Param("resourceId") UUID resourceId,
                        @Param("resourceType") ResourceType resourceType,
                        @Param("startTime") Instant startTime,
                        @Param("endTime") Instant endTime,
                        @Param("cancelledStatus") ReservationStatus cancelledStatus,
                        @Param("excludedReservationId") UUID excludedReservationId);
}
