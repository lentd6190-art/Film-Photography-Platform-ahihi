package com.lentd6190art.fpp.booking.reservation;

import com.lentd6190art.fpp.booking.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.booking.reservation.dto.ResourceOwnershipItemRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ResourceOwnershipValidationRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ServiceSessionCheckInRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ServiceSessionCheckoutRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ServiceSessionResponse;
import com.lentd6190art.fpp.booking.reservation.dto.SessionAdditionalServiceRequest;
import com.lentd6190art.fpp.booking.reservation.dto.SessionAdditionalServiceResponse;
import com.lentd6190art.fpp.booking.reservation.dto.SessionResourceResponse;
import com.lentd6190art.fpp.booking.reservation.dto.SessionResourceUsageUpdateRequest;
import com.lentd6190art.fpp.booking.security.ProviderAuthenticationDetails;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ServiceSessionService {

    private final ReservationRepository reservationRepository;
    private final ServiceSessionRepository serviceSessionRepository;
    private final ResourceAllocationRepository resourceAllocationRepository;
    private final SessionResourceRepository sessionResourceRepository;
    private final SessionAdditionalServiceRepository sessionAdditionalServiceRepository;
    private final BookingCatalogClient bookingCatalogClient;

    public ServiceSessionService(
            ReservationRepository reservationRepository,
            ServiceSessionRepository serviceSessionRepository,
            ResourceAllocationRepository resourceAllocationRepository,
            SessionResourceRepository sessionResourceRepository,
            SessionAdditionalServiceRepository sessionAdditionalServiceRepository,
            BookingCatalogClient bookingCatalogClient) {

        this.reservationRepository = reservationRepository;
        this.serviceSessionRepository = serviceSessionRepository;
        this.resourceAllocationRepository = resourceAllocationRepository;
        this.sessionResourceRepository = sessionResourceRepository;
        this.sessionAdditionalServiceRepository = sessionAdditionalServiceRepository;
        this.bookingCatalogClient = bookingCatalogClient;
    }

    @Transactional
    public ServiceSessionResponse checkIn(ServiceSessionCheckInRequest request) {
        if (request == null || request.bookingReference() == null
                || request.bookingReference().isBlank()) {
            throw new IllegalArgumentException("Booking reference is required");
        }

        UUID providerId = getCurrentProviderId();

        String bookingReference = request.bookingReference()
                .trim()
                .toUpperCase(Locale.ROOT);

        Reservation reservation = reservationRepository
                .findWithLockByBookingReference(bookingReference)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reservation was not found"));

        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Only confirmed reservations can be checked in");
        }

        if (serviceSessionRepository.findByReservationId(reservation.getId()).isPresent()) {
            throw new IllegalStateException(
                    "A service session already exists for this reservation");
        }

        validateProviderOwnership(reservation, providerId);

        List<ResourceAllocation> activeAllocations = resourceAllocationRepository.findAllByReservationIdAndStatus(
                reservation.getId(),
                AllocationStatus.ACTIVE);

        Instant checkInTime = Instant.now();

        ServiceSession session = new ServiceSession(
                reservation,
                providerId,
                checkInTime);

        ServiceSession savedSession = serviceSessionRepository.saveAndFlush(session);

        List<SessionResource> sessionResources = activeAllocations.stream()
                .map(allocation -> new SessionResource(savedSession, allocation))
                .toList();

        if (!sessionResources.isEmpty()) {
            sessionResourceRepository.saveAll(sessionResources);
        }

        return toResponse(savedSession);
    }

    public ServiceSessionResponse getSession(UUID sessionId) {
        UUID providerId = getCurrentProviderId();

        ServiceSession session = serviceSessionRepository
                .findByIdAndProviderId(sessionId, providerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Service session was not found"));

        return toResponse(session);
    }

    @Transactional
    public ServiceSessionResponse updateResourceUsage(
            UUID sessionId,
            UUID sessionResourceId,
            SessionResourceUsageUpdateRequest request) {

        UUID providerId = getCurrentProviderId();

        ServiceSession session = serviceSessionRepository
                .findWithLockByIdAndProviderId(sessionId, providerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Service session was not found"));

        if (session.getStatus() != SessionStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "Resource usage can only be updated during an active session");
        }

        SessionResource sessionResource = sessionResourceRepository
                .findByIdAndSession_Id(sessionResourceId, sessionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Session resource was not found"));

        if (request == null) {
            throw new IllegalArgumentException(
                    "Resource usage update request is required");
        }

        sessionResource.updateUsageNotes(request.usageNotes());
        sessionResourceRepository.save(sessionResource);

        return toResponse(session);
    }

    @Transactional
    public ServiceSessionResponse checkout(
            UUID sessionId,
            ServiceSessionCheckoutRequest request) {

        UUID providerId = getCurrentProviderId();

        ServiceSession session = serviceSessionRepository
                .findWithLockByIdAndProviderId(sessionId, providerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Service session was not found"));

        if (session.getStatus() != SessionStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "Only active service sessions can be checked out");
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Checkout request is required");
        }

        List<SessionAdditionalServiceRequest> requestedServices = request.additionalServices() == null
                ? List.of()
                : request.additionalServices();

        List<SessionAdditionalService> additionalServices = new ArrayList<>();
        BigDecimal additionalCharges = BigDecimal.ZERO;

        for (SessionAdditionalServiceRequest serviceRequest : requestedServices) {
            if (serviceRequest == null) {
                throw new IllegalArgumentException(
                        "Additional service entry must not be null");
            }

            SessionAdditionalService additionalService = new SessionAdditionalService(
                    session,
                    serviceRequest.serviceName(),
                    serviceRequest.quantity(),
                    serviceRequest.unitPrice(),
                    serviceRequest.notes());

            additionalServices.add(additionalService);
            additionalCharges = additionalCharges.add(
                    additionalService.getSubtotal());
        }

        Reservation reservation = session.getReservation();

        if (additionalCharges.compareTo(BigDecimal.ZERO) > 0) {
            reservation.addAdditionalCharges(additionalCharges);
        }

        if (!additionalServices.isEmpty()) {
            sessionAdditionalServiceRepository.saveAll(additionalServices);
        }

        session.complete(Instant.now(), request.notes());
        reservation.changeStatus(ReservationStatus.COMPLETED);

        List<ResourceAllocation> activeAllocations = resourceAllocationRepository.findAllByReservationIdAndStatus(
                reservation.getId(),
                AllocationStatus.ACTIVE);

        activeAllocations.forEach(ResourceAllocation::release);

        if (!activeAllocations.isEmpty()) {
            resourceAllocationRepository.saveAll(activeAllocations);
        }

        return toResponse(session);
    }

    private void validateProviderOwnership(
            Reservation reservation,
            UUID providerId) {

        if (reservation.getServicePackageId() != null) {
            if (!providerId.equals(reservation.getServicePackageProviderId())) {
                throw new AccessDeniedException(
                        "This reservation belongs to another service provider");
            }
        }

        List<ResourceAllocation> allocations = resourceAllocationRepository.findAllByReservationIdAndStatus(
                reservation.getId(),
                AllocationStatus.ACTIVE);

        if (allocations.isEmpty()) {
            if (reservation.getServicePackageId() == null) {
                throw new IllegalStateException(
                        "Confirmed reservation has no active resource allocations");
            }
            return;
        }

        List<ResourceOwnershipItemRequest> resources = allocations.stream()
                .map(allocation -> new ResourceOwnershipItemRequest(
                        allocation.getResourceType(),
                        allocation.getResourceId()))
                .toList();

        bookingCatalogClient.validateResourceOwnership(
                new ResourceOwnershipValidationRequest(resources));
    }

    private UUID getCurrentProviderId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getDetails() instanceof ProviderAuthenticationDetails details)
                || details.providerId() == null) {
            throw new AccessDeniedException(
                    "Authenticated service provider is required");
        }

        return details.providerId();
    }

    private ServiceSessionResponse toResponse(ServiceSession session) {
        List<SessionResourceResponse> resources = sessionResourceRepository
                .findAllBySession_IdOrderByCreatedAtAsc(session.getId())
                .stream()
                .map(resource -> new SessionResourceResponse(
                        resource.getId(),
                        resource.getAllocation().getId(),
                        resource.getResourceId(),
                        resource.getResourceType(),
                        resource.getQuantity(),
                        resource.getUsageNotes(),
                        resource.getCreatedAt()))
                .toList();

        List<SessionAdditionalServiceResponse> additionalServices = sessionAdditionalServiceRepository
                .findAllBySession_IdOrderByCreatedAtAsc(session.getId())
                .stream()
                .map(service -> new SessionAdditionalServiceResponse(
                        service.getId(),
                        service.getServiceName(),
                        service.getQuantity(),
                        service.getUnitPrice(),
                        service.getSubtotal(),
                        service.getNotes(),
                        service.getCreatedAt()))
                .toList();

        Reservation reservation = session.getReservation();

        return new ServiceSessionResponse(
                session.getId(),
                reservation.getId(),
                reservation.getBookingReference(),
                session.getProviderId(),
                session.getStatus(),
                session.getSessionStart(),
                session.getSessionEnd(),
                session.getActualDurationMinutes(),
                session.getNotes(),
                reservation.getTotalAmount(),
                resources,
                additionalServices,
                session.getCreatedAt());
    }
}