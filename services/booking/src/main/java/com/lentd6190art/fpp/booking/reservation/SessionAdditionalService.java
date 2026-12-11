package com.lentd6190art.fpp.booking.reservation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "session_additional_services")
public class SessionAdditionalService {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private ServiceSession session;

    @Column(name = "service_name", nullable = false, length = 200)
    private String serviceName;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SessionAdditionalService() {
        // Required by JPA.
    }

    public SessionAdditionalService(
            ServiceSession session,
            String serviceName,
            Integer quantity,
            BigDecimal unitPrice,
            String notes) {
        if (session == null) {
            throw new IllegalArgumentException("Session is required");
        }

        if (serviceName == null || serviceName.isBlank()
                || serviceName.length() > 200) {
            throw new IllegalArgumentException(
                    "Service name must contain 1 to 200 characters");
        }

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero");
        }

        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0
                || unitPrice.scale() > 2
                || unitPrice.precision() > 12) {
            throw new IllegalArgumentException(
                    "Unit price must be non-negative with at most 2 decimal places");
        }

        this.session = session;
        this.serviceName = serviceName.trim();
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        BigDecimal calculatedSubtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
        if (calculatedSubtotal.precision() > 12) {
            throw new IllegalArgumentException(
                    "Additional service subtotal exceeds the maximum supported amount");
        }

        this.subtotal = calculatedSubtotal;
                this.notes = notes;
}

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public ServiceSession getSession() {
        return session;
    }

    public String getServiceName() {
        return serviceName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
