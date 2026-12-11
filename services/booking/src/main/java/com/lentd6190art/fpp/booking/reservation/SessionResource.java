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
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "session_resources", uniqueConstraints = {
        @UniqueConstraint(name = "uq_session_resources_allocation", columnNames = { "session_id", "allocation_id" })
})
public class SessionResource {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private ServiceSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "allocation_id", nullable = false)
    private ResourceAllocation allocation;

    @Column(name = "resource_id", nullable = false)
    private UUID resourceId;

    @Column(name = "resource_type", nullable = false, length = 30)
    private String resourceType;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "usage_notes", columnDefinition = "TEXT")
    private String usageNotes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SessionResource() {
        // Required by JPA.
    }

    public SessionResource(
            ServiceSession session,
            ResourceAllocation allocation) {
        if (session == null || allocation == null) {
            throw new IllegalArgumentException(
                    "Session and allocation are required");
        }

        if (allocation.getStatus() != AllocationStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Only active allocations can be tracked");
        }

        this.session = session;
        this.allocation = allocation;
        this.resourceId = allocation.getResourceId();
        this.resourceType = allocation.getResourceType().name();
        this.quantity = allocation.getQuantity();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public void updateUsageNotes(String usageNotes) {
        this.usageNotes = usageNotes;
    }

    public UUID getId() {
        return id;
    }

    public ServiceSession getSession() {
        return session;
    }

    public ResourceAllocation getAllocation() {
        return allocation;
    }

    public UUID getResourceId() {
        return resourceId;
    }

    public String getResourceType() {
        return resourceType;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public String getUsageNotes() {
        return usageNotes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
