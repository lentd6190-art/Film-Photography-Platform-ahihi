package com.lentd6190art.fpp.booking.reservation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "resource_allocations")
public class ResourceAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "reservation_id", nullable = false)
    private UUID reservationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "reservation_resource_id",
            referencedColumnName = "id",
            nullable = false
    )
    private ReservationResource reservationResource;

    @Column(name = "resource_id", nullable = false)
    private UUID resourceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 30)
    private ResourceType resourceType;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AllocationStatus status = AllocationStatus.ACTIVE;

    @Column(name = "allocated_at", nullable = false, updatable = false)
    private Instant allocatedAt;

    @Column(name = "released_at")
    private Instant releasedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ResourceAllocation() {
        // Required by JPA.
    }

    public ResourceAllocation(
            UUID reservationId,
            ReservationResource reservationResource,
            Instant startTime,
            Instant endTime
    ) {
        if (reservationId == null || reservationResource == null) {
            throw new IllegalArgumentException(
                    "Reservation and reservation resource are required"
            );
        }

        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException(
                    "Allocation end time must be after start time"
            );
        }

        this.reservationId = reservationId;
        this.reservationResource = reservationResource;
        this.resourceId = reservationResource.getResourceId();
        this.resourceType = reservationResource.getResourceType();
        this.quantity = reservationResource.getQuantity();
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = AllocationStatus.ACTIVE;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (allocatedAt == null) {
            allocatedAt = now;
        }
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void release() {
        if (status != AllocationStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active allocations can be released"
            );
        }

        status = AllocationStatus.RELEASED;
        releasedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getReservationId() {
        return reservationId;
    }

    public ReservationResource getReservationResource() {
        return reservationResource;
    }

    public UUID getResourceId() {
        return resourceId;
    }

    public ResourceType getResourceType() {
        return resourceType;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public AllocationStatus getStatus() {
        return status;
    }

    public Instant getAllocatedAt() {
        return allocatedAt;
    }

    public Instant getReleasedAt() {
        return releasedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
