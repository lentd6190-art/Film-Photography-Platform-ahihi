
package com.lentd6190art.fpp.booking.reservation;

import com.lentd6190art.fpp.booking.reservation.dto.ReservationCreateRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationResponse;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationUpdateRequest;

import jakarta.validation.Valid;

import java.util.UUID;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /**
     * Creates a reservation for the authenticated photographer.
     */
    @PostMapping
    public ResponseEntity<ReservationResponse> createReservation(
            @Valid @RequestBody ReservationCreateRequest request) {

        ReservationResponse response = reservationService.createReservation(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Returns the authenticated photographer's reservations.
     */
    @GetMapping
    public ResponseEntity<Page<ReservationResponse>> getMyReservations(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return ResponseEntity.ok(
                reservationService.getMyReservations(pageable));
    }

    /**
     * Returns a reservation belonging to the authenticated photographer.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponse> getReservationById(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                reservationService.getReservationById(id));
    }

    /**
     * Updates a pending reservation.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ReservationResponse> updateReservation(
            @PathVariable UUID id,
            @Valid @RequestBody ReservationUpdateRequest request) {

        return ResponseEntity.ok(
                reservationService.updateReservation(id, request));
    }

    /**
     * Confirms a pending reservation and allocates its resources.
     */
    @PostMapping("/{id}/confirm")
    public ResponseEntity<ReservationResponse> confirmReservation(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                reservationService.confirmReservation(id));
    }

    /**
     * Returns allocation history for a reservation.
     */
    @GetMapping("/{id}/allocations")
    public ResponseEntity<List<ReservationAllocationResponse>> getReservationAllocations(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                reservationService.getReservationAllocations(id));
    }

    /**
     * Cancels a reservation without deleting its history.
     */
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ReservationResponse> cancelReservation(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                reservationService.cancelReservation(id));
    }
}
