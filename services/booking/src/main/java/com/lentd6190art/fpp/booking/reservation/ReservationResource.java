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
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;


@Entity
@Table(name = "reservation_resources")
public class ReservationResource {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    // Resource Service owns this resource. Store its UUID only.
    @Column(name = "resource_id", nullable = false)
    private UUID resourceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 30)
    private ResourceType resourceType;

    @Column(nullable = false)
    private Integer quantity = 1;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ReservationResource() {
        // Required by JPA.
    }

    public ReservationResource(
            UUID resourceId,
            ResourceType resourceType,
            Integer quantity,
            BigDecimal unitPrice
    ) {
        setResourceId(resourceId);
        setResourceType(resourceType);
        setQuantity(quantity);
        setUnitPrice(unitPrice);
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public void setReservation(Reservation reservation) {
        this.reservation = reservation;
    }

    public void setResourceId(UUID resourceId) {
        if (resourceId == null) {
            throw new IllegalArgumentException(
                    "Resource ID must not be null"
            );
        }

        this.resourceId = resourceId;
    }

    public void setResourceType(ResourceType resourceType) {
        if (resourceType == null) {
            throw new IllegalArgumentException(
                    "Resource type must not be null"
            );
        }

        this.resourceType = resourceType;
    }

    public void setQuantity(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Resource quantity must be greater than zero"
            );
        }

        this.quantity = quantity;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Resource unit price must not be negative"
            );
        }

        this.unitPrice = unitPrice;
    }

    public UUID getId() {
        return id;
    }

    public Reservation getReservation() {
        return reservation;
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

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}