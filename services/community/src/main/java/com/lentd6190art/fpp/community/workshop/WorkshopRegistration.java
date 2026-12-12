package com.lentd6190art.fpp.community.workshop;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "workshop_registrations")
@IdClass(WorkshopRegistrationId.class)
public class WorkshopRegistration {

    @Id
    @Column(name = "workshop_id", nullable = false)
    private UUID workshopId;

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private WorkshopRegistrationStatus status = WorkshopRegistrationStatus.REGISTERED;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt;

    @PrePersist
    protected void onCreate() {
        if (registeredAt == null)
            registeredAt = Instant.now();
    }

    protected WorkshopRegistration() {
    }

    public WorkshopRegistration(UUID workshopId, UUID userId) {
        this.workshopId = workshopId;
        this.userId = userId;
    }

    public UUID getWorkshopId() {
        return workshopId;
    }

    public UUID getUserId() {
        return userId;
    }

    public WorkshopRegistrationStatus getStatus() {
        return status;
    }

    public void setStatus(WorkshopRegistrationStatus status) {
        this.status = status;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }
}