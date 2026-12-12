package com.lentd6190art.fpp.booking.reservation;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ServiceSessionRepository
                extends JpaRepository<ServiceSession, UUID> {

        Optional<ServiceSession> findByReservationId(UUID reservationId);

        Optional<ServiceSession> findByIdAndProviderId(
                        UUID sessionId,
                        UUID providerId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                        SELECT s
                        FROM ServiceSession s
                        WHERE s.id = :sessionId
                          AND s.providerId = :providerId
                        """)
        Optional<ServiceSession> findWithLockByIdAndProviderId(
                        @Param("sessionId") UUID sessionId,
                        @Param("providerId") UUID providerId);
}
