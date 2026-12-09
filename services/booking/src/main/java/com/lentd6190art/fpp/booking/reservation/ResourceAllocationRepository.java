package com.lentd6190art.fpp.booking.reservation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ResourceAllocationRepository
        extends JpaRepository<ResourceAllocation, UUID> {

    List<ResourceAllocation> findAllByReservationIdOrderByAllocatedAtDesc(
            UUID reservationId);

    List<ResourceAllocation> findAllByReservationIdAndStatus(
            UUID reservationId,
            AllocationStatus status);
}