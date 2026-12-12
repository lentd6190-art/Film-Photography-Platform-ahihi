
package com.lentd6190art.fpp.booking.reservation;

import com.lentd6190art.fpp.booking.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.booking.exception.ResourceUnavailableException;
import com.lentd6190art.fpp.booking.reservation.dto.BookingCatalogResponse;
import com.lentd6190art.fpp.booking.reservation.dto.BookingServicePackageResponse;
import com.lentd6190art.fpp.booking.reservation.dto.BookingPackageResourceResponse;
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
    private final ServiceSessionRepository serviceSessionRepository;

    public ReservationService(
            ReservationRepository reservationRepository,
            ResourceAllocationRepository resourceAllocationRepository,
            BookingCatalogClient bookingCatalogClient,
            EntityManager entityManager,
            ServiceSessionRepository serviceSessionRepository) {
        this.reservationRepository = reservationRepository;
        this.resourceAllocationRepository = resourceAllocationRepository;
        this.bookingCatalogClient = bookingCatalogClient;
        this.entityManager = entityManager;
        this.serviceSessionRepository = serviceSessionRepository;
    }

    @Transactional
    public ReservationResponse createReservation(
            ReservationCreateRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Reservation request is required");
        }

        UUID photographerId = getCurrentPhotographerId();
        validateSchedule(request.startTime(), request.endTime());

        boolean hasPackage = request.servicePackageId() != null;
        boolean hasIndividualResources =
                request.resources() != null && !request.resources().isEmpty();

        if (hasPackage == hasIndividualResources) {
            throw new IllegalArgumentException(
                    "Select exactly one service package or a non-empty resource list");
        }

        Reservation reservation = new Reservation(
                photographerId,
                request.startTime(),
                request.endTime(),
                request.notes());

        List<ReservationResource> resources = new ArrayList<>();
        Set<String> requestedResources = new HashSet<>();

        if (hasPackage) {
            BookingServicePackageResponse servicePackage =
                    bookingCatalogClient.getServicePackage(request.servicePackageId());

            validateServicePackageCatalog(request.servicePackageId(), servicePackage);

            reservation.selectServicePackage(
                    servicePackage.id(),
                    servicePackage.providerId(),
                    servicePackage.name(),
                    servicePackage.basePrice());

            for (BookingPackageResourceResponse packageResource : servicePackage.resources()) {
                if (packageResource == null) {
                    throw new ResourceUnavailableException(
                            "Service package contains an invalid resource");
                }

                if (!Boolean.TRUE.equals(packageResource.required())) {
                    continue;
                }

                ReservationResourceRequest resourceRequest =
                        new ReservationResourceRequest(
                                packageResource.resourceId(),
                                packageResource.resourceType(),
                                packageResource.quantity());

                resources.add(buildReservationResource(
                        resourceRequest,
                        requestedResources));
            }
        } else {
            for (ReservationResourceRequest resourceRequest : request.resources()) {
                resources.add(buildReservationResource(
                        resourceRequest,
                        requestedResources));
            }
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

    private void validateServicePackageCatalog(
            UUID requestedPackageId,
            BookingServicePackageResponse servicePackage) {

        if (servicePackage == null
                || servicePackage.id() == null
                || !requestedPackageId.equals(servicePackage.id())
                || servicePackage.providerId() == null) {
            throw new ResourceNotFoundException(
                    "Requested service package was not found");
        }

        if (servicePackage.name() == null
                || servicePackage.name().isBlank()
                || servicePackage.basePrice() == null
                || servicePackage.basePrice().compareTo(BigDecimal.ZERO) < 0
                || servicePackage.durationMinutes() == null
                || servicePackage.durationMinutes() <= 0
                || servicePackage.resources() == null) {
            throw new ResourceUnavailableException(
                    "Service package configuration is invalid");
        }
    }

    private ReservationResource buildReservationResource(
            ReservationResourceRequest resourceRequest,
            Set<String> requestedResources) {

        if (resourceRequest == null
                || resourceRequest.resourceId() == null
                || resourceRequest.resourceType() == null
                || resourceRequest.quantity() == null
                || resourceRequest.quantity() <= 0) {
            throw new IllegalArgumentException(
                    "Resource ID, type and positive quantity are required");
        }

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

        return new ReservationResource(
                catalogResource.id(),
                resourceRequest.resourceType(),
                resourceRequest.quantity(),
                catalogResource.unitPrice());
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
        if (reservation.getServicePackageId() != null) {
            Set<String> existingResourceKeys = new HashSet<>();

            for (ReservationResource resource : reservation.getResources()) {
                existingResourceKeys.add(
                        resource.getResourceType() + ":"
                                + resource.getResourceId() + ":"
                                + resource.getQuantity());
            }

            Set<String> requestedResourceKeys = new HashSet<>();

            for (ReservationResourceRequest resource : request.resources()) {
                requestedResourceKeys.add(
                        resource.resourceType() + ":"
                                + resource.resourceId() + ":"
                                + resource.quantity());
            }

            if (requestedResourceKeys.size() != request.resources().size()
                    || !existingResourceKeys.equals(requestedResourceKeys)) {
                throw new IllegalArgumentException(
                        "Resources included in a service package reservation cannot be changed");
            }

            validateAvailabilityAndConflicts(
                    reservation.getResources(),
                    request.startTime(),
                    request.endTime(),
                    reservation.getId());

            reservation.updateSchedule(
                    request.startTime(),
                    request.endTime(),
                    request.notes());

            reservation.recalculateTotalAmount();

            return toResponse(reservation);
        }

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
                        || type == ResourceType.EQUIPMENT
                        || type == ResourceType.CONSUMABLE) {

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
                serviceSessionRepository.findByReservationId(reservation.getId())
                        .filter(session -> session.getStatus() == SessionStatus.IN_PROGRESS)
                        .ifPresent(session -> {
                                throw new IllegalStateException(
                                        "Reservation cannot be cancelled while its service session is in progress");
                        });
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
                reservation.getUpdatedAt(),
                reservation.getServicePackageId(),
                reservation.getServicePackageName(),
                reservation.getServicePackagePrice(),
                reservation.getBookingReference());
    }

    private void validateAvailabilityAndConflicts(
            List<ReservationResource> resources,
            Instant startTime,
            Instant endTime,
            UUID excludedReservationId) {

        List<ReservationResource> lockedResources = resources.stream()
                .sorted(Comparator.comparing(resource ->
                        resource.getResourceType().name() + ":"
                                + resource.getResourceId()))
                .toList();

        // Acquire transaction-level locks in deterministic order.
        for (ReservationResource resource : lockedResources) {
            String lockKey = resource.getResourceType().name()
                    + ":" + resource.getResourceId();

            Query query = entityManager.createNativeQuery(
                    "SELECT pg_advisory_xact_lock(hashtextextended(:lockKey, 0))");

            query.setParameter("lockKey", lockKey);
            query.getResultList();
        }

        OffsetDateTime start = OffsetDateTime.ofInstant(startTime, ZoneOffset.UTC);
        OffsetDateTime end = OffsetDateTime.ofInstant(endTime, ZoneOffset.UTC);

        for (ReservationResource resource : lockedResources) {
            ResourceType type = resource.getResourceType();
            UUID resourceId = resource.getResourceId();

            // Consumables are inventory-based, not time-slot availability resources.
            if (type == ResourceType.CREATIVE_SPACE
                    || type == ResourceType.EQUIPMENT) {

                boolean available = bookingCatalogClient.checkAvailability(
                        type,
                        resourceId,
                        start,
                        end);

                if (!available) {
                    throw new ResourceUnavailableException(
                            "Resource is unavailable for the requested time slot");
                }
            }

            if (type == ResourceType.CREATIVE_SPACE) {
                boolean conflict = reservationRepository.existsConflict(
                        resourceId,
                        ResourceType.CREATIVE_SPACE,
                        startTime,
                        endTime,
                        List.of(
                                ReservationStatus.PENDING,
                                ReservationStatus.CONFIRMED),
                        excludedReservationId);

                if (conflict) {
                    throw new ResourceUnavailableException(
                            "Creative space already has a reservation during the requested time slot");
                }

            } else if (type == ResourceType.EQUIPMENT
                    || type == ResourceType.CONSUMABLE) {

                BookingCatalogResponse catalogResource =
                        bookingCatalogClient.getResource(type, resourceId);

                Integer availableQuantity = catalogResource.availableQuantity();

                if (availableQuantity == null || availableQuantity < 0) {
                    throw new ResourceUnavailableException(
                            "Resource inventory capacity is invalid");
                }

                Long pendingQuantity =
                        reservationRepository.sumPendingEquipmentQuantity(
                                resourceId,
                                type,
                                startTime,
                                endTime,
                                ReservationStatus.PENDING,
                                excludedReservationId);

                Long activeQuantity =
                        reservationRepository.sumActiveEquipmentAllocationQuantity(
                                resourceId,
                                type,
                                startTime,
                                endTime,
                                AllocationStatus.ACTIVE,
                                excludedReservationId);

                long totalReserved = pendingQuantity
                        + activeQuantity
                        + resource.getQuantity();

                if (totalReserved > availableQuantity) {
                    throw new ResourceUnavailableException(
                            type == ResourceType.CONSUMABLE
                                    ? "Consumable stock is insufficient for the requested reservation"
                                    : "Equipment capacity is insufficient for the requested time slot");
                }

            } else {
                throw new IllegalArgumentException(
                        "Unsupported reservation resource type: " + type);
            }
        }
    }
}