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
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "service_sessions", uniqueConstraints = {
        @UniqueConstraint(name = "uq_service_sessions_reservation", columnNames = "reservation_id")
})
public class ServiceSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @Column(name = "provider_id")
    private UUID providerId;

    @Column(name = "session_start", nullable = false)
    private Instant sessionStart;

    @Column(name = "session_end")
    private Instant sessionEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SessionStatus status = SessionStatus.SCHEDULED;

    @Column(name = "actual_duration_minutes")
    private Integer actualDurationMinutes;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ServiceSession() {
        // Required by JPA.
    }

    public ServiceSession(
            Reservation reservation,
            UUID providerId,
            Instant sessionStart) {
        if (reservation == null || providerId == null || sessionStart == null) {
            throw new IllegalArgumentException(
                    "Reservation, provider and session start are required");
        }

        this.reservation = reservation;
        this.providerId = providerId;
        this.sessionStart = sessionStart;
        this.status = SessionStatus.IN_PROGRESS;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public void complete(Instant checkoutTime, String notes) {
        if (status != SessionStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "Only an active session can be completed");
        }

        if (checkoutTime == null || !checkoutTime.isAfter(sessionStart)) {
            throw new IllegalArgumentException(
                    "Checkout time must be after check-in time");
        }

        this.sessionEnd = checkoutTime;
        this.actualDurationMinutes = Math.toIntExact(
                java.time.Duration.between(sessionStart, checkoutTime).toMinutes());
        this.status = SessionStatus.COMPLETED;

        if (notes != null && !notes.isBlank()) {
            this.notes = notes;
        }
    }

    public void cancel() {
        if (status != SessionStatus.SCHEDULED) {
            throw new IllegalStateException(
                    "Only a scheduled session can be cancelled");
        }

        this.status = SessionStatus.CANCELLED;
    }

    public UUID getId() {
        return id;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public UUID getProviderId() {
        return providerId;
    }

    public Instant getSessionStart() {
        return sessionStart;
    }

    public Instant getSessionEnd() {
        return sessionEnd;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public Integer getActualDurationMinutes() {
        return actualDurationMinutes;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
