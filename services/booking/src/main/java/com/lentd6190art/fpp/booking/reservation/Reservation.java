package com.lentd6190art.fpp.booking.reservation;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Locale;

@Entity
@Table(name = "reservations")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Identity Service user ID. No cross-service foreign key.
    @Column(name = "user_id", nullable = false)
    private UUID photographerId;

    @Column(name = "service_package_id")
    private UUID servicePackageId;

    @Column(name = "service_package_name", length = 200)
    private String servicePackageName;

    @Column(name = "service_package_price", precision = 12, scale = 2)
    private BigDecimal servicePackagePrice;

    @Column(
            name = "booking_reference",
            nullable = false,
            unique = true,
            length = 32
    )
    private String bookingReference;

    @Column(name = "service_package_provider_id")
    private UUID servicePackageProviderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReservationStatus status;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(
            mappedBy = "reservation",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<ReservationResource> resources = new ArrayList<>();

    protected Reservation() {
        // Required by JPA.
    }

    public Reservation(
            UUID photographerId,
            Instant startTime,
            Instant endTime,
            String notes
    ) {
        this.photographerId = photographerId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.notes = notes;
        this.status = ReservationStatus.PENDING;
        this.totalAmount = BigDecimal.ZERO;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (createdAt == null) {
            createdAt = now;
        }

        updatedAt = now;

        if (status == null) {
            status = ReservationStatus.PENDING;
        }

        if (totalAmount == null) {
            totalAmount = BigDecimal.ZERO;
        }

        if (bookingReference == null) {
            bookingReference = UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .toUpperCase(Locale.ROOT);
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void addResource(ReservationResource resource) {
        if (resource == null) {
            throw new IllegalArgumentException(
                    "Reservation resource must not be null"
            );
        }

        resources.add(resource);
        resource.setReservation(this);
    }

    public void removeResource(ReservationResource resource) {
        if (resource == null) {
            return;
        }

        resources.remove(resource);
        resource.setReservation(null);
    }

    public void replaceResources(List<ReservationResource> newResources) {
        resources.clear();

        if (newResources == null) {
            return;
        }

        newResources.forEach(this::addResource);
    }

    public void selectServicePackage(
            UUID packageId,
            UUID providerId,
            String packageName,
            BigDecimal packagePrice) {

        if (packageId == null
            || providerId == null
            || packageName == null
            || packageName.isBlank()
            || packagePrice == null
            || packagePrice.compareTo(BigDecimal.ZERO) < 0) {
        throw new IllegalArgumentException(
                "Invalid service package snapshot");
        }

        this.servicePackageId = packageId;
        this.servicePackageProviderId = providerId;
        this.servicePackageName = packageName;
        this.servicePackagePrice = packagePrice;
    }

    public void recalculateTotalAmount() {
        if (servicePackageId != null) {
            totalAmount = servicePackagePrice.setScale(2, RoundingMode.HALF_UP);
            return;
        }
        Duration duration = Duration.between(startTime, endTime);

        BigDecimal durationInHours = BigDecimal.valueOf(duration.getSeconds())
                .add(BigDecimal.valueOf(duration.getNano(), 9))
                .divide(BigDecimal.valueOf(3600), 10, RoundingMode.HALF_UP);

        totalAmount = resources.stream()
                .map(resource -> {
                    BigDecimal subtotal = resource.getUnitPrice()
                            .multiply(BigDecimal.valueOf(resource.getQuantity()));

                    if (resource.getResourceType() == ResourceType.CREATIVE_SPACE) {
                        subtotal = subtotal.multiply(durationInHours);
                    }

                    return subtotal.setScale(2, RoundingMode.HALF_UP);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public void updateSchedule(
            Instant startTime,
            Instant endTime,
            String notes
    ) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.notes = notes;
    }

    public void addAdditionalCharges(BigDecimal amount) {
    if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
        throw new IllegalArgumentException(
                "Additional charges must be non-negative");
    }

    BigDecimal updatedTotal;

    try {
        updatedTotal = totalAmount.add(amount)
                .setScale(2, RoundingMode.UNNECESSARY);
    } catch (ArithmeticException exception) {
        throw new IllegalArgumentException(
                "Additional charges must have at most 2 decimal places");
    }

    if (updatedTotal.precision() > 12) {
        throw new IllegalArgumentException(
                "Reservation total exceeds the maximum supported amount");
    }

    this.totalAmount = updatedTotal;
    }

    public void changeStatus(ReservationStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "Reservation status must not be null"
            );
        }

        this.status = newStatus;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPhotographerId() {
        return photographerId;
    }

    public UUID getServicePackageId() {
        return servicePackageId;
    }

    public String getServicePackageName() {
        return servicePackageName;
    }

    public BigDecimal getServicePackagePrice() {
        return servicePackagePrice;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<ReservationResource> getResources() {
        return Collections.unmodifiableList(resources);
    }

    public String getBookingReference() {
        return bookingReference;
    }

    public UUID getServicePackageProviderId() {
        return servicePackageProviderId;
    }
}