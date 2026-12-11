
package com.lentd6190art.fpp.booking.reservation;

import com.lentd6190art.fpp.booking.reservation.dto.*;
import com.lentd6190art.fpp.booking.security.ProviderAuthenticationDetails;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServiceSessionServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private ServiceSessionRepository serviceSessionRepository;

    @Mock
    private ResourceAllocationRepository resourceAllocationRepository;

    @Mock
    private SessionResourceRepository sessionResourceRepository;

    @Mock
    private SessionAdditionalServiceRepository sessionAdditionalServiceRepository;

    @Mock
    private BookingCatalogClient bookingCatalogClient;

    @InjectMocks
    private ServiceSessionService serviceSessionService;

    private UUID providerId;
    private UUID reservationId;
    private UUID sessionId;
    private UUID resourceId;

    @BeforeEach
    void setUp() {
        providerId = UUID.randomUUID();
        reservationId = UUID.randomUUID();
        sessionId = UUID.randomUUID();
        resourceId = UUID.randomUUID();

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                providerId.toString(),
                null,
                List.of(() -> "ROLE_SERVICE_PROVIDER"));

        authentication.setDetails(
                new ProviderAuthenticationDetails(providerId));

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ---------------------------------------------------------
    // CHECK-IN
    // ---------------------------------------------------------

    @Test
    void checkIn_withConfirmedReservation_shouldCreateSessionAndTrackResources() {
        Reservation reservation = createConfirmedReservation();

        ResourceAllocation allocation = createActiveAllocation(reservation);

        when(reservationRepository.findWithLockByBookingReference(
                "ABCDEF1234567890ABCDEF1234567890"))
                .thenReturn(Optional.of(reservation));

        when(serviceSessionRepository.findByReservationId(reservationId))
                .thenReturn(Optional.empty());

        when(resourceAllocationRepository.findAllByReservationIdAndStatus(
                reservationId,
                AllocationStatus.ACTIVE))
                .thenReturn(List.of(allocation));

        when(serviceSessionRepository.saveAndFlush(any(ServiceSession.class)))
                .thenAnswer(invocation -> {
                    ServiceSession session = invocation.getArgument(0);

                    ReflectionTestUtils.setField(session, "id", sessionId);
                    ReflectionTestUtils.setField(
                            session, "createdAt", Instant.now());

                    return session;
                });

        when(sessionResourceRepository
                .findAllBySession_IdOrderByCreatedAtAsc(sessionId))
                .thenReturn(List.of());

        when(sessionAdditionalServiceRepository
                .findAllBySession_IdOrderByCreatedAtAsc(sessionId))
                .thenReturn(List.of());

        ServiceSessionResponse response = serviceSessionService.checkIn(
                new ServiceSessionCheckInRequest(
                        "abcdef1234567890abcdef1234567890"));

        assertNotNull(response);

        verify(reservationRepository)
                .findWithLockByBookingReference(
                        "ABCDEF1234567890ABCDEF1234567890");

        verify(serviceSessionRepository)
                .saveAndFlush(any(ServiceSession.class));

        verify(sessionResourceRepository)
                .saveAll(argThat(resources -> countItems(resources) == 1));

        verify(bookingCatalogClient)
                .validateResourceOwnership(any(
                        ResourceOwnershipValidationRequest.class));
    }

    @Test
    void checkIn_withNullRequest_shouldThrowException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> serviceSessionService.checkIn(null));

        verifyNoInteractions(reservationRepository);
    }

    @Test
    void checkIn_withBlankBookingReference_shouldThrowException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> serviceSessionService.checkIn(
                        new ServiceSessionCheckInRequest("  ")));

        verifyNoInteractions(reservationRepository);
    }

    @Test
    void checkIn_withUnknownBookingReference_shouldThrowException() {
        when(reservationRepository.findWithLockByBookingReference(anyString()))
                .thenReturn(Optional.empty());

        assertThrows(
                com.lentd6190art.fpp.booking.exception.ResourceNotFoundException.class,
                () -> serviceSessionService.checkIn(
                        new ServiceSessionCheckInRequest(
                                "ABCDEF1234567890ABCDEF1234567890")));
    }

    @Test
    void checkIn_withUnconfirmedReservation_shouldThrowException() {
        Reservation reservation = createConfirmedReservation();
        reservation.changeStatus(ReservationStatus.PENDING);

        when(reservationRepository.findWithLockByBookingReference(anyString()))
                .thenReturn(Optional.of(reservation));

        assertThrows(
                IllegalStateException.class,
                () -> serviceSessionService.checkIn(
                        new ServiceSessionCheckInRequest(
                                "ABCDEF1234567890ABCDEF1234567890")));

        verify(serviceSessionRepository, never())
                .saveAndFlush(any());
    }

    @Test
    void checkIn_whenSessionAlreadyExists_shouldThrowException() {
        Reservation reservation = createConfirmedReservation();

        when(reservationRepository.findWithLockByBookingReference(anyString()))
                .thenReturn(Optional.of(reservation));

        when(serviceSessionRepository.findByReservationId(reservationId))
                .thenReturn(Optional.of(mock(ServiceSession.class)));

        assertThrows(
                IllegalStateException.class,
                () -> serviceSessionService.checkIn(
                        new ServiceSessionCheckInRequest(
                                "ABCDEF1234567890ABCDEF1234567890")));

        verify(serviceSessionRepository, never())
                .saveAndFlush(any());
    }

    @Test
    void checkIn_whenProviderDoesNotOwnPackage_shouldThrowException() {
        Reservation reservation = createConfirmedReservation();

        reservation.selectServicePackage(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Darkroom Package",
                new BigDecimal("500000"));

        when(reservationRepository.findWithLockByBookingReference(anyString()))
                .thenReturn(Optional.of(reservation));

        when(serviceSessionRepository.findByReservationId(reservationId))
                .thenReturn(Optional.empty());

        assertThrows(
                AccessDeniedException.class,
                () -> serviceSessionService.checkIn(
                        new ServiceSessionCheckInRequest(
                                "ABCDEF1234567890ABCDEF1234567890")));

        verify(serviceSessionRepository, never())
                .saveAndFlush(any());
    }

    @Test
    void checkIn_whenResourceOwnershipIsDenied_shouldThrowException() {
        Reservation reservation = createConfirmedReservation();

        ResourceAllocation allocation = createActiveAllocation(reservation);

        when(reservationRepository.findWithLockByBookingReference(anyString()))
                .thenReturn(Optional.of(reservation));

        when(serviceSessionRepository.findByReservationId(reservationId))
                .thenReturn(Optional.empty());

        when(resourceAllocationRepository.findAllByReservationIdAndStatus(
                reservationId,
                AllocationStatus.ACTIVE))
                .thenReturn(List.of(allocation));

        doThrow(new AccessDeniedException("Resource ownership denied"))
                .when(bookingCatalogClient)
                .validateResourceOwnership(any(
                        ResourceOwnershipValidationRequest.class));

        assertThrows(
                AccessDeniedException.class,
                () -> serviceSessionService.checkIn(
                        new ServiceSessionCheckInRequest(
                                "ABCDEF1234567890ABCDEF1234567890")));

        verify(serviceSessionRepository, never())
                .saveAndFlush(any());
    }

    @Test
    void checkIn_withoutActiveAllocationsAndWithoutPackage_shouldThrowException() {
        Reservation reservation = createConfirmedReservation();

        when(reservationRepository.findWithLockByBookingReference(anyString()))
                .thenReturn(Optional.of(reservation));

        when(serviceSessionRepository.findByReservationId(reservationId))
                .thenReturn(Optional.empty());

        when(resourceAllocationRepository.findAllByReservationIdAndStatus(
                reservationId,
                AllocationStatus.ACTIVE))
                .thenReturn(List.of());

        assertThrows(
                IllegalStateException.class,
                () -> serviceSessionService.checkIn(
                        new ServiceSessionCheckInRequest(
                                "ABCDEF1234567890ABCDEF1234567890")));

        verify(serviceSessionRepository, never())
                .saveAndFlush(any());
    }

    // ---------------------------------------------------------
    // GET SESSION / AUTHORIZATION
    // ---------------------------------------------------------

    @Test
    void getSession_whenSessionDoesNotBelongToProvider_shouldThrowNotFound() {
        when(serviceSessionRepository.findByIdAndProviderId(
                sessionId, providerId))
                .thenReturn(Optional.empty());

        assertThrows(
                com.lentd6190art.fpp.booking.exception.ResourceNotFoundException.class,
                () -> serviceSessionService.getSession(sessionId));
    }

    @Test
    void getSession_withoutProviderAuthentication_shouldThrowAccessDenied() {
        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> serviceSessionService.getSession(sessionId));

        verifyNoInteractions(serviceSessionRepository);
    }

    // ---------------------------------------------------------
    // RESOURCE USAGE
    // ---------------------------------------------------------

    @Test
    void updateResourceUsage_duringActiveSession_shouldSaveUsageNotes() {
        Reservation reservation = createConfirmedReservation();

        ServiceSession session = createActiveSession(reservation);

        ResourceAllocation allocation = createActiveAllocation(reservation);

        SessionResource sessionResource = new SessionResource(session, allocation);

        UUID sessionResourceId = UUID.randomUUID();

        ReflectionTestUtils.setField(
                sessionResource, "id", sessionResourceId);

        when(serviceSessionRepository.findWithLockByIdAndProviderId(
                sessionId, providerId))
                .thenReturn(Optional.of(session));

        when(sessionResourceRepository.findByIdAndSession_Id(
                sessionResourceId, sessionId))
                .thenReturn(Optional.of(sessionResource));

        when(sessionResourceRepository
                .findAllBySession_IdOrderByCreatedAtAsc(sessionId))
                .thenReturn(List.of());

        when(sessionAdditionalServiceRepository
                .findAllBySession_IdOrderByCreatedAtAsc(sessionId))
                .thenReturn(List.of());

        ServiceSessionResponse response = serviceSessionService.updateResourceUsage(
                sessionId,
                sessionResourceId,
                new SessionResourceUsageUpdateRequest(
                        "Camera returned in good condition"));

        assertNotNull(response);

        assertEquals(
                "Camera returned in good condition",
                sessionResource.getUsageNotes());

        verify(sessionResourceRepository).save(sessionResource);
    }

    @Test
    void updateResourceUsage_whenSessionIsCompleted_shouldThrowException() {
        Reservation reservation = createConfirmedReservation();

        ServiceSession session = createActiveSession(reservation);
        session.complete(
                Instant.now().plusSeconds(60),
                "Completed");

        when(serviceSessionRepository.findWithLockByIdAndProviderId(
                sessionId, providerId))
                .thenReturn(Optional.of(session));

        assertThrows(
                IllegalStateException.class,
                () -> serviceSessionService.updateResourceUsage(
                        sessionId,
                        UUID.randomUUID(),
                        new SessionResourceUsageUpdateRequest("Usage notes")));

        verify(sessionResourceRepository, never())
                .save(any());
    }

    @Test
    void updateResourceUsage_withResourceFromAnotherSession_shouldThrowNotFound() {
        Reservation reservation = createConfirmedReservation();

        ServiceSession session = createActiveSession(reservation);

        UUID unknownResourceId = UUID.randomUUID();

        when(serviceSessionRepository.findWithLockByIdAndProviderId(
                sessionId, providerId))
                .thenReturn(Optional.of(session));

        when(sessionResourceRepository.findByIdAndSession_Id(
                unknownResourceId, sessionId))
                .thenReturn(Optional.empty());

        assertThrows(
                com.lentd6190art.fpp.booking.exception.ResourceNotFoundException.class,
                () -> serviceSessionService.updateResourceUsage(
                        sessionId,
                        unknownResourceId,
                        new SessionResourceUsageUpdateRequest("Usage notes")));

        verify(sessionResourceRepository, never())
                .save(any());
    }

    // ---------------------------------------------------------
    // CHECKOUT
    // ---------------------------------------------------------

    @Test
    void checkout_withAdditionalServices_shouldCompleteSessionAndReleaseAllocations() {
        Reservation reservation = createConfirmedReservation();

        ReflectionTestUtils.setField(
                reservation,
                "totalAmount",
                new BigDecimal("100000.00"));

        ServiceSession session = createActiveSession(reservation);

        ResourceAllocation allocation = createActiveAllocation(reservation);

        SessionAdditionalServiceRequest additionalService = new SessionAdditionalServiceRequest(
                "Film developing",
                2,
                new BigDecimal("150000.00"),
                "Additional film rolls");

        when(serviceSessionRepository.findWithLockByIdAndProviderId(
                sessionId, providerId))
                .thenReturn(Optional.of(session));

        when(resourceAllocationRepository.findAllByReservationIdAndStatus(
                reservationId,
                AllocationStatus.ACTIVE))
                .thenReturn(List.of(allocation));

        when(sessionResourceRepository
                .findAllBySession_IdOrderByCreatedAtAsc(sessionId))
                .thenReturn(List.of());

        when(sessionAdditionalServiceRepository
                .findAllBySession_IdOrderByCreatedAtAsc(sessionId))
                .thenReturn(List.of());

        ServiceSessionResponse response = serviceSessionService.checkout(
                sessionId,
                new ServiceSessionCheckoutRequest(
                        "Service completed",
                        List.of(additionalService)));

        assertNotNull(response);

        assertEquals(
                new BigDecimal("400000.00"),
                reservation.getTotalAmount());

        assertEquals(
                ReservationStatus.COMPLETED,
                reservation.getStatus());

        assertEquals(
                SessionStatus.COMPLETED,
                session.getStatus());

        assertNotNull(session.getSessionEnd());
        assertNotNull(session.getActualDurationMinutes());
        assertEquals("Service completed", session.getNotes());

        assertEquals(
                AllocationStatus.RELEASED,
                allocation.getStatus());

        assertNotNull(allocation.getReleasedAt());

        verify(sessionAdditionalServiceRepository)
                .saveAll(argThat(services -> countItems(services) == 1));

        verify(resourceAllocationRepository)
                .saveAll(argThat(allocations -> countItems(allocations) == 1));
    }

    @Test
    void checkout_withoutAdditionalServices_shouldCompleteSession() {
        Reservation reservation = createConfirmedReservation();

        ServiceSession session = createActiveSession(reservation);

        when(serviceSessionRepository.findWithLockByIdAndProviderId(
                sessionId, providerId))
                .thenReturn(Optional.of(session));

        when(resourceAllocationRepository.findAllByReservationIdAndStatus(
                reservationId,
                AllocationStatus.ACTIVE))
                .thenReturn(List.of());

        when(sessionResourceRepository
                .findAllBySession_IdOrderByCreatedAtAsc(sessionId))
                .thenReturn(List.of());

        when(sessionAdditionalServiceRepository
                .findAllBySession_IdOrderByCreatedAtAsc(sessionId))
                .thenReturn(List.of());

        serviceSessionService.checkout(
                sessionId,
                new ServiceSessionCheckoutRequest(
                        "No additional service",
                        null));

        assertEquals(
                SessionStatus.COMPLETED,
                session.getStatus());

        assertEquals(
                ReservationStatus.COMPLETED,
                reservation.getStatus());

        verify(sessionAdditionalServiceRepository, never())
                .saveAll(any());
    }

    @Test
    void checkout_whenSessionAlreadyCompleted_shouldThrowException() {
        Reservation reservation = createConfirmedReservation();

        ServiceSession session = createActiveSession(reservation);
        session.complete(
                Instant.now().plusSeconds(60),
                "Already completed");

        when(serviceSessionRepository.findWithLockByIdAndProviderId(
                sessionId, providerId))
                .thenReturn(Optional.of(session));

        assertThrows(
                IllegalStateException.class,
                () -> serviceSessionService.checkout(
                        sessionId,
                        new ServiceSessionCheckoutRequest(
                                null, null)));

        verify(resourceAllocationRepository, never())
                .saveAll(any());
    }

    @Test
    void checkout_withNullRequest_shouldThrowException() {
        Reservation reservation = createConfirmedReservation();

        ServiceSession session = createActiveSession(reservation);

        when(serviceSessionRepository.findWithLockByIdAndProviderId(
                sessionId, providerId))
                .thenReturn(Optional.of(session));

        assertThrows(
                IllegalArgumentException.class,
                () -> serviceSessionService.checkout(sessionId, null));
    }

    @Test
    void checkout_withInvalidAdditionalService_shouldThrowException() {
        Reservation reservation = createConfirmedReservation();

        ServiceSession session = createActiveSession(reservation);

        SessionAdditionalServiceRequest invalidService = new SessionAdditionalServiceRequest(
                "Invalid service",
                0,
                new BigDecimal("100000"),
                null);

        when(serviceSessionRepository.findWithLockByIdAndProviderId(
                sessionId, providerId))
                .thenReturn(Optional.of(session));

        assertThrows(
                IllegalArgumentException.class,
                () -> serviceSessionService.checkout(
                        sessionId,
                        new ServiceSessionCheckoutRequest(
                                null,
                                List.of(invalidService))));

        verify(sessionAdditionalServiceRepository, never())
                .saveAll(any());
    }

    // ---------------------------------------------------------
    // TEST DATA HELPERS
    // ---------------------------------------------------------

    private Reservation createConfirmedReservation() {
        Reservation reservation = new Reservation(
                UUID.randomUUID(),
                Instant.now().plusSeconds(3600),
                Instant.now().plusSeconds(7200),
                "Test reservation");

        ReflectionTestUtils.setField(
                reservation, "id", reservationId);

        ReflectionTestUtils.setField(
                reservation,
                "bookingReference",
                "ABCDEF1234567890ABCDEF1234567890");

        ReflectionTestUtils.setField(
                reservation,
                "createdAt",
                Instant.now());

        ReflectionTestUtils.setField(
                reservation,
                "totalAmount",
                new BigDecimal("100000.00"));

        reservation.changeStatus(ReservationStatus.CONFIRMED);

        return reservation;
    }

    private ServiceSession createActiveSession(Reservation reservation) {
        ServiceSession session = new ServiceSession(
                reservation,
                providerId,
                Instant.now().minusSeconds(3600));

        ReflectionTestUtils.setField(
                session, "id", sessionId);

        ReflectionTestUtils.setField(
                session, "createdAt", Instant.now());

        return session;
    }

    private ResourceAllocation createActiveAllocation(
            Reservation reservation) {

        ReservationResource reservationResource = new ReservationResource(
                resourceId,
                ResourceType.EQUIPMENT,
                1,
                new BigDecimal("150000.00"));

        reservationResource.setReservation(reservation);

        return new ResourceAllocation(
                reservationId,
                reservationResource,
                Instant.now().minusSeconds(3600),
                Instant.now().plusSeconds(3600));
    }

    private static long countItems(Iterable<?> items) {
        long count = 0;

        for (Object ignored : items) {
            count++;
        }

        return count;
    }
}
