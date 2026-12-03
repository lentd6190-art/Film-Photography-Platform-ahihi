package com.lentd6190art.fpp.booking.reservation;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository
        extends JpaRepository<Reservation, UUID> {

    /**
     * Finds a reservation only when it belongs to the specified photographer.
     * Resources are loaded together for detail responses.
     */
    @EntityGraph(attributePaths = "resources")
    Optional<Reservation> findByIdAndPhotographerId(
            UUID reservationId,
            UUID photographerId
    );

    /**
     * Returns only the current photographer's reservations.
     * Pagination is applied at database level.
     */
    Page<Reservation> findAllByPhotographerId(
            UUID photographerId,
            Pageable pageable
    );
}