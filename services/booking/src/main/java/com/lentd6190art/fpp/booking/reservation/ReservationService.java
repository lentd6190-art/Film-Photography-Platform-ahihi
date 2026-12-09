
package com.lentd6190art.fpp.booking.reservation;

import com.lentd6190art.fpp.booking.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.booking.exception.ResourceUnavailableException;
import com.lentd6190art.fpp.booking.reservation.dto.BookingCatalogResponse;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationCreateRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationResourceRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationResponse;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationResourceResponse;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationUpdateRequest;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

@Service
@Transactional(readOnly = true)
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final ResourceAllocationRepository resourceAllocationRepository;
    private final BookingCatalogClient bookingCatalogClient;
    private final EntityManager entityManager;

    public ReservationService(
            ReservationRepository reservationRepository,
            ResourceAllocationRepository resourceAllocationRepository,
            BookingCatalogClient bookingCatalogClient,
            EntityManager entityManager) {
        this.reservationRepository = reservationRepository;
        this.resourceAllocationRepository = resourceAllocationRepository;
        this.bookingCatalogClient = bookingCatalogClient;
        this.entityManager = entityManager;
    }

    @Transactional
    public ReservationResponse createReservation(
            ReservationCreateRequest request) {
                UUID photographerId = getCurrentPhotographerId();

        validateSchedule(request.startTime(), request.endTime());

        Reservation reservation = new Reservation(
                photographerId,
                request.startTime(),
                request.endTime(),
                request.notes());

        List<ReservationResource> resources = new ArrayList<>();

        Set<String> requestedResources = new HashSet<>();

        for (ReservationResourceRequest resourceRequest : request.resources()) {

            String resourceKey = resourceRequest.resourceType()
                    + ":" + resourceRequest.resourceId();

            if (!requestedResources.add(resourceKey)) {
                throw new IllegalArgumentException(
                        "Duplicate resource in reservation request");
            }

            validateSupportedResourceType(resourceRequest.resourceType());

            BookingCatalogResponse catalogResource = bookingCatalogClient.getResource(
                    resourceRequest.resourceType(),
                    resourceRequest.resourceId());

            validateCatalogResource(
                    resourceRequest,
                    catalogResource);

            ReservationResource reservationResource = new ReservationResource(
                    catalogResource.id(),
                    resourceRequest.resourceType(),
                    resourceRequest.quantity(),
                    catalogResource.unitPrice());

            resources.add(reservationResource);
        }

        validateAvailabilityAndConflicts(
                resources,
                request.startTime(),
                request.endTime(),
                null);
        reservation.replaceResources(resources);
        reservation.recalculateTotalAmount();

        Reservation savedReservation = reservationRepository.save(reservation);

        return toResponse(savedReservation);
    }

    public Page<ReservationResponse> getMyReservations(Pageable pageable) {
        UUID photographerId = getCurrentPhotographerId();

        return reservationRepository
                .findAllByPhotographerId(photographerId, pageable)
                .map(this::toResponse);
    }

    public ReservationResponse getReservationById(UUID reservationId) {
        UUID photographerId = getCurrentPhotographerId();

        Reservation reservation = reservationRepository
                .findByIdAndPhotographerId(reservationId, photographerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reservation was not found"));

        return toResponse(reservation);
    }

    public List<ReservationAllocationResponse> getReservationAllocations(
                UUID reservationId) {

        UUID photographerId = getCurrentPhotographerId();

        reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId
        ).orElseThrow(() -> new ResourceNotFoundException(
                "Reservation was not found"));

        return resourceAllocationRepository
                .findAllByReservationIdOrderByAllocatedAtDesc(reservationId)
                .stream()
                .map(ReservationAllocationResponse::from)
                .toList();
        }

    @Transactional
    public ReservationResponse updateReservation(
            UUID reservationId,
            ReservationUpdateRequest request) {
        UUID photographerId = getCurrentPhotographerId();

        Reservation reservation = reservationRepository
                .findWithLockByIdAndPhotographerId(reservationId, photographerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reservation was not found"));

        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending reservations can be updated");
        }

        validateSchedule(request.startTime(), request.endTime());

        List<ReservationResource> resources = new ArrayList<>();
        Set<String> requestedResources = new HashSet<>();

        for (ReservationResourceRequest resourceRequest : request.resources()) {
            String resourceKey = resourceRequest.resourceType()
                    + ":" + resourceRequest.resourceId();

            if (!requestedResources.add(resourceKey)) {
                throw new IllegalArgumentException(
                        "Duplicate resource in reservation request");
            }

            validateSupportedResourceType(resourceRequest.resourceType());

            BookingCatalogResponse catalogResource = bookingCatalogClient.getResource(
                    resourceRequest.resourceType(),
                    resourceRequest.resourceId());

            validateCatalogResource(resourceRequest, catalogResource);

            resources.add(new ReservationResource(
                    catalogResource.id(),
                    resourceRequest.resourceType(),
                    resourceRequest.quantity(),
                    catalogResource.unitPrice()));
        }

        validateAvailabilityAndConflicts(
                resources,
                request.startTime(),
                request.endTime(),
                reservation.getId());

        reservation.updateSchedule(
                request.startTime(),
                request.endTime(),
                request.notes());

        reservation.replaceResources(resources);
        reservation.recalculateTotalAmount();

        return toResponse(reservation);
    }

        @Transactional
        public ReservationResponse confirmReservation(UUID reservationId) {
        UUID photographerId = getCurrentPhotographerId();

        Reservation reservation = reservationRepository
                .findWithLockByIdAndPhotographerId(reservationId, photographerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reservation was not found"));

        if (reservation.getStatus() != ReservationStatus.PENDING) {
                throw new IllegalStateException(
                        "Only pending reservations can be confirmed");
        }

        validateAvailabilityAndConflicts(
                reservation.getResources(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getId());

        List<ResourceAllocation> allocations = new ArrayList<>();

        for (ReservationResource resource : reservation.getResources()) {
                ResourceType type = resource.getResourceType();

                if (type == ResourceType.CREATIVE_SPACE
                        || type == ResourceType.EQUIPMENT) {

                allocations.add(new ResourceAllocation(
                        reservation.getId(),
                        resource,
                        reservation.getStartTime(),
                        reservation.getEndTime()));
                }
        }

        resourceAllocationRepository.saveAll(allocations);

        reservation.changeStatus(ReservationStatus.CONFIRMED);

        return toResponse(reservation);
        }

        @Transactional
        public ReservationResponse cancelReservation(UUID reservationId) {
        UUID photographerId = getCurrentPhotographerId();

        Reservation reservation = reservationRepository
                .findWithLockByIdAndPhotographerId(reservationId, photographerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reservation was not found"));

        ReservationStatus currentStatus = reservation.getStatus();

        if (currentStatus != ReservationStatus.PENDING
                && currentStatus != ReservationStatus.CONFIRMED) {
                throw new IllegalStateException(
                        "Only pending or confirmed reservations can be cancelled");
        }

        if (currentStatus == ReservationStatus.CONFIRMED) {
                List<ResourceAllocation> activeAllocations =
                        resourceAllocationRepository.findAllByReservationIdAndStatus(
                                reservation.getId(),
                                AllocationStatus.ACTIVE);

                activeAllocations.forEach(ResourceAllocation::release);

                resourceAllocationRepository.saveAll(activeAllocations);
        }

        reservation.changeStatus(ReservationStatus.CANCELLED);

        return toResponse(reservation);
        }

    private UUID getCurrentPhotographerId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Authenticated photographer is required");
        }

        try {
            return UUID.fromString(authentication.getName());
        } catch (IllegalArgumentException exception) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Invalid photographer identity");
        }
    }

    private void validateSchedule(Instant startTime, Instant endTime) {
        if (startTime == null || endTime == null
                || !startTime.isBefore(endTime)) {
            throw new IllegalArgumentException(
                    "Start time must be before end time");
        }
    }

    private void validateSupportedResourceType(ResourceType resourceType) {
        if (resourceType == ResourceType.SERVICE_PACKAGE) {
            throw new IllegalArgumentException(
                    "Service packages are not supported for reservations yet");
        }
    }

    private void validateCatalogResource(
            ReservationResourceRequest request,
            BookingCatalogResponse catalogResource) {

        if (request.resourceType() == ResourceType.SERVICE_PACKAGE) {
            throw new IllegalArgumentException(
                    "Service packages are not supported for reservations yet"
            );
        }

        if (catalogResource == null
                || catalogResource.id() == null
                || !catalogResource.id().equals(request.resourceId())) {
            throw new ResourceNotFoundException(
                    "Requested resource was not found");
        }

        if (!request.resourceType().name().equals(catalogResource.resourceType())) {
            throw new IllegalArgumentException(
                    "Resource type does not match catalog response");
        }

        if (catalogResource.unitPrice() == null
                || catalogResource.unitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Resource catalog returned an invalid unit price");
        }

        if (catalogResource.availableQuantity() == null
                || request.quantity() > catalogResource.availableQuantity()) {
            throw new ResourceUnavailableException(
                    "Requested resource quantity is not available");
        }
    }

    private ReservationResponse toResponse(Reservation reservation) {
        List<ReservationResourceResponse> resourceResponses = reservation.getResources().stream()
                .map(resource -> {
                    BigDecimal subtotal = resource.getUnitPrice()
                            .multiply(BigDecimal.valueOf(resource.getQuantity()));

                    if (resource.getResourceType() == ResourceType.CREATIVE_SPACE) {
                        Duration duration = Duration.between(
                                reservation.getStartTime(),
                                reservation.getEndTime());

                        BigDecimal hours = BigDecimal.valueOf(duration.getSeconds())
                                .add(BigDecimal.valueOf(duration.getNano(), 9))
                                .divide(
                                        BigDecimal.valueOf(3600),
                                        10,
                                        RoundingMode.HALF_UP);

                        subtotal = subtotal.multiply(hours);
                    }

                    return new ReservationResourceResponse(
                            resource.getId(),
                            resource.getResourceId(),
                            resource.getResourceType(),
                            resource.getQuantity(),
                            resource.getUnitPrice(),
                            subtotal.setScale(2, RoundingMode.HALF_UP));
                })
                .toList();

        return new ReservationResponse(
                reservation.getId(),
                reservation.getPhotographerId(),
                reservation.getStatus(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getTotalAmount(),
                reservation.getNotes(),
                resourceResponses,
                reservation.getCreatedAt(),
                reservation.getUpdatedAt());
    }

    private void validateAvailabilityAndConflicts(
                List<ReservationResource> resources,
                Instant startTime,
                Instant endTime,
                UUID excludedReservationId) {

        List<ReservationResource> reusableResources = resources.stream()
                .filter(resource ->
                        resource.getResourceType() == ResourceType.CREATIVE_SPACE
                        || resource.getResourceType() == ResourceType.EQUIPMENT)
                .sorted(Comparator.comparing(resource ->
                        resource.getResourceType().name() + ":" + resource.getResourceId()))
                .toList();

        // Acquire transaction-level locks in deterministic order.
        for (ReservationResource resource : reusableResources) {
                String lockKey = resource.getResourceType().name()
                        + ":" + resource.getResourceId();

                Query query = entityManager.createNativeQuery(
                        "SELECT pg_advisory_xact_lock(hashtextextended(:lockKey, 0))");

                query.setParameter("lockKey", lockKey);
                query.getResultList();
        }

        OffsetDateTime start = OffsetDateTime.ofInstant(startTime, ZoneOffset.UTC);
        OffsetDateTime end = OffsetDateTime.ofInstant(endTime, ZoneOffset.UTC);

        for (ReservationResource resource : reusableResources) {

                boolean available = bookingCatalogClient.checkAvailability(
                        resource.getResourceType(),
                        resource.getResourceId(),
                        start,
                        end);

                if (!available) {
                throw new ResourceUnavailableException(
                        "Resource is unavailable for the requested time slot");
                }

                if (resource.getResourceType() == ResourceType.CREATIVE_SPACE) {

                boolean conflict = reservationRepository.existsConflict(
                        resource.getResourceId(),
                        ResourceType.CREATIVE_SPACE,
                        startTime,
                        endTime,
                        List.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED),
                        excludedReservationId);

                if (conflict) {
                        throw new ResourceUnavailableException(
                                "Creative space already has a reservation during the requested time slot");
                }

                } else if (resource.getResourceType() == ResourceType.EQUIPMENT) {

                BookingCatalogResponse catalogResource =
                        bookingCatalogClient.getResource(
                                ResourceType.EQUIPMENT,
                                resource.getResourceId());

                if (catalogResource.availableQuantity() == null
                        || catalogResource.availableQuantity() < 1) {
                        throw new ResourceUnavailableException(
                                "Equipment inventory capacity is invalid");
                }

                Long pendingQuantity =
                        reservationRepository.sumPendingEquipmentQuantity(
                                resource.getResourceId(),
                                ResourceType.EQUIPMENT,
                                startTime,
                                endTime,
                                ReservationStatus.PENDING,
                                excludedReservationId);

                Long activeQuantity =
                        reservationRepository.sumActiveEquipmentAllocationQuantity(
                                resource.getResourceId(),
                                ResourceType.EQUIPMENT,
                                startTime,
                                endTime,
                                AllocationStatus.ACTIVE,
                                excludedReservationId);

                long totalReserved = pendingQuantity + activeQuantity
                        + resource.getQuantity();

                if (totalReserved > catalogResource.availableQuantity()) {
                        throw new ResourceUnavailableException(
                                "Equipment capacity is insufficient for the requested time slot");
                }
                }
        }
        }
}
