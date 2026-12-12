
package com.lentd6190art.fpp.booking.reservation;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;


public interface ReservationRepository
                extends JpaRepository<Reservation, UUID> {

        @EntityGraph(attributePaths = "resources")
        Optional<Reservation> findByIdAndPhotographerId(
                        UUID reservationId,
                        UUID photographerId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                SELECT r
                FROM Reservation r
                WHERE r.id = :reservationId
                  AND r.photographerId = :photographerId
                """)
        Optional<Reservation> findWithLockByIdAndPhotographerId(
                @Param("reservationId") UUID reservationId,
                @Param("photographerId") UUID photographerId);

        Page<Reservation> findAllByPhotographerId(
                        UUID photographerId,
                        Pageable pageable);

                @Query("""
                SELECT CASE WHEN COUNT(r) > 0 THEN TRUE ELSE FALSE END
                FROM Reservation r
                JOIN r.resources rr
                WHERE rr.resourceId = :resourceId
                  AND rr.resourceType = :resourceType
                  AND r.status IN :blockingStatuses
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
                @Param("blockingStatuses") java.util.Collection<ReservationStatus> blockingStatuses,
                @Param("excludedReservationId") UUID excludedReservationId);

        @Query("""
                  SELECT COALESCE(SUM(rr.quantity), 0)
                  FROM Reservation r
                  JOIN r.resources rr
                  WHERE rr.resourceId = :resourceId
                  AND rr.resourceType = :resourceType
                  AND r.status = :pendingStatus
                  AND r.startTime < :endTime
                  AND r.endTime > :startTime
                  AND (:excludedReservationId IS NULL
                      OR r.id <> :excludedReservationId)
                """)
        Long sumPendingEquipmentQuantity(
                        @Param("resourceId") UUID resourceId,
                        @Param("resourceType") ResourceType resourceType,
                        @Param("startTime") Instant startTime,
                        @Param("endTime") Instant endTime,
                        @Param("pendingStatus") ReservationStatus pendingStatus,
                        @Param("excludedReservationId") UUID excludedReservationId);

        @Query("""
                        SELECT COALESCE(SUM(a.quantity), 0)
                        FROM ResourceAllocation a
                        WHERE a.resourceId = :resourceId
                          AND a.resourceType = :resourceType
                          AND a.status = :activeStatus
                          AND a.startTime < :endTime
                          AND a.endTime > :startTime
                          AND (:excludedReservationId IS NULL
                               OR a.reservationId <> :excludedReservationId)
                        """)
        Long sumActiveEquipmentAllocationQuantity(
                        @Param("resourceId") UUID resourceId,
                        @Param("resourceType") ResourceType resourceType,
                        @Param("startTime") Instant startTime,
                        @Param("endTime") Instant endTime,
                        @Param("activeStatus") AllocationStatus activeStatus,
                        @Param("excludedReservationId") UUID excludedReservationId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                SELECT r
                FROM Reservation r
                WHERE r.bookingReference = :bookingReference
                """)
        Optional<Reservation> findWithLockByBookingReference(
                @Param("bookingReference") String bookingReference);
}
