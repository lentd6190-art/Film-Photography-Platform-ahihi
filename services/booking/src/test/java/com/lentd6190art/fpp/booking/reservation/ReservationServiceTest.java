package com.lentd6190art.fpp.booking.reservation;

import com.lentd6190art.fpp.booking.reservation.dto.BookingCatalogResponse;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationCreateRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationUpdateRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationResourceRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationResponse;

import com.lentd6190art.fpp.booking.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.booking.exception.ResourceUnavailableException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private BookingCatalogClient bookingCatalogClient;

    @Mock
    private EntityManager entityManager;

    @Mock
    private Query nativeQuery;

    @InjectMocks
    private ReservationService reservationService;

    private UUID photographerId;

    @BeforeEach
    void setUp() {
        photographerId = UUID.randomUUID();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        photographerId.toString(),
                        null,
                        List.of(() -> "ROLE_PHOTOGRAPHER")));
        lenient().when(entityManager.createNativeQuery(anyString()))
                .thenReturn(nativeQuery);

        lenient().when(nativeQuery.getResultList())
                .thenReturn(List.of());

        lenient().when(bookingCatalogClient.checkAvailability(
                any(ResourceType.class),
                any(UUID.class),
                any(),
                any())).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createReservation_shouldCalculateTotalAmountCorrectly() {
        UUID creativeSpaceId = UUID.randomUUID();
        UUID equipmentId = UUID.randomUUID();

        Instant startTime = Instant.parse("2026-12-10T08:00:00Z");
        Instant endTime = Instant.parse("2026-12-10T09:30:00Z");

        ReservationCreateRequest request = new ReservationCreateRequest(
                startTime,
                endTime,
                "Test reservation",
                List.of(
                        new ReservationResourceRequest(
                                creativeSpaceId,
                                ResourceType.CREATIVE_SPACE,
                                1),
                        new ReservationResourceRequest(
                                equipmentId,
                                ResourceType.EQUIPMENT,
                                2)));

        when(bookingCatalogClient.getResource(
                ResourceType.CREATIVE_SPACE,
                creativeSpaceId)).thenReturn(new BookingCatalogResponse(
                        creativeSpaceId,
                        "CREATIVE_SPACE",
                        "Darkroom Studio",
                        "Test studio",
                        new BigDecimal("100000"),
                        "HOUR",
                        1,
                        null));

        when(bookingCatalogClient.getResource(
                ResourceType.EQUIPMENT,
                equipmentId)).thenReturn(new BookingCatalogResponse(
                        equipmentId,
                        "EQUIPMENT",
                        "Film Camera",
                        "Test camera",
                        new BigDecimal("50000"),
                        "BOOKING",
                        5,
                        null));

        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationResponse response = reservationService.createReservation(request);

        assertNotNull(response);
        assertEquals(photographerId, response.photographerId());
        assertEquals(ReservationStatus.PENDING, response.status());
        assertEquals(new BigDecimal("250000.00"), response.totalAmount());
        assertEquals(2, response.resources().size());

        verify(bookingCatalogClient, times(2))
                .getResource(any(ResourceType.class), any(UUID.class));

        verify(reservationRepository).save(any(Reservation.class));
    }

    @Test
    void createReservation_shouldRejectInvalidSchedule() {
        Instant startTime = Instant.parse("2026-12-10T10:00:00Z");
        Instant endTime = Instant.parse("2026-12-10T09:00:00Z");

        ReservationCreateRequest request = new ReservationCreateRequest(
                startTime,
                endTime,
                "Invalid schedule",
                List.of(
                        new ReservationResourceRequest(
                                UUID.randomUUID(),
                                ResourceType.CREATIVE_SPACE,
                                1)));

        assertThrows(
                IllegalArgumentException.class,
                () -> reservationService.createReservation(request));

        verifyNoInteractions(bookingCatalogClient);
        verifyNoInteractions(reservationRepository);
    }

    @Test
    void createReservation_shouldRejectResourceNotFound() {
        UUID resourceId = UUID.randomUUID();

        ReservationCreateRequest request = new ReservationCreateRequest(
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Resource does not exist",
                List.of(
                        new ReservationResourceRequest(
                                resourceId,
                                ResourceType.CREATIVE_SPACE,
                                1)));

        when(bookingCatalogClient.getResource(
                ResourceType.CREATIVE_SPACE,
                resourceId)).thenThrow(
                        new ResourceNotFoundException(
                                "Requested resource was not found"));

        assertThrows(
                ResourceNotFoundException.class,
                () -> reservationService.createReservation(request));

        verify(bookingCatalogClient).getResource(
                ResourceType.CREATIVE_SPACE,
                resourceId);

        verifyNoInteractions(reservationRepository);
    }

    @Test
    void createReservation_shouldRejectInsufficientResourceQuantity() {
        UUID equipmentId = UUID.randomUUID();

        ReservationCreateRequest request = new ReservationCreateRequest(
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Insufficient equipment quantity",
                List.of(
                        new ReservationResourceRequest(
                                equipmentId,
                                ResourceType.EQUIPMENT,
                                3)));

        when(bookingCatalogClient.getResource(
                ResourceType.EQUIPMENT,
                equipmentId)).thenReturn(new BookingCatalogResponse(
                        equipmentId,
                        "EQUIPMENT",
                        "Film Camera",
                        "Test camera",
                        new BigDecimal("50000"),
                        "BOOKING",
                        2,
                        null));

        assertThrows(
                ResourceUnavailableException.class,
                () -> reservationService.createReservation(request));

        verify(bookingCatalogClient).getResource(
                ResourceType.EQUIPMENT,
                equipmentId);

        verifyNoInteractions(reservationRepository);
    }

    @Test
    void createReservation_shouldRejectUnsupportedServicePackage() {
        ReservationCreateRequest request = new ReservationCreateRequest(
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Unsupported service package",
                List.of(
                        new ReservationResourceRequest(
                                UUID.randomUUID(),
                                ResourceType.SERVICE_PACKAGE,
                                1)));

        assertThrows(
                IllegalArgumentException.class,
                () -> reservationService.createReservation(request));

        verifyNoInteractions(bookingCatalogClient);
        verifyNoInteractions(reservationRepository);
    }

    @Test
    void updateReservation_shouldRejectUnsupportedServicePackage() {
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation(
                photographerId,
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Existing reservation");

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.of(reservation));

        ReservationUpdateRequest request = new ReservationUpdateRequest(
                Instant.parse("2026-12-10T10:00:00Z"),
                Instant.parse("2026-12-10T11:00:00Z"),
                "Updated reservation",
                List.of(
                        new ReservationResourceRequest(
                                UUID.randomUUID(),
                                ResourceType.SERVICE_PACKAGE,
                                1)));

        assertThrows(
                IllegalArgumentException.class,
                () -> reservationService.updateReservation(
                        reservationId,
                        request));

        assertEquals(
                "Existing reservation",
                reservation.getNotes());

        verifyNoInteractions(bookingCatalogClient);
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void updateReservation_shouldRejectConfirmedReservation() {
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation(
                photographerId,
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Confirmed reservation");

        reservation.changeStatus(ReservationStatus.CONFIRMED);

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.of(reservation));

        ReservationUpdateRequest request = new ReservationUpdateRequest(
                Instant.parse("2026-12-10T10:00:00Z"),
                Instant.parse("2026-12-10T11:00:00Z"),
                "Updated reservation",
                List.of(
                        new ReservationResourceRequest(
                                UUID.randomUUID(),
                                ResourceType.CREATIVE_SPACE,
                                1)));

        assertThrows(
                IllegalStateException.class,
                () -> reservationService.updateReservation(
                        reservationId,
                        request));

        assertEquals(
                ReservationStatus.CONFIRMED,
                reservation.getStatus());

        assertEquals(
                "Confirmed reservation",
                reservation.getNotes());

        verifyNoInteractions(bookingCatalogClient);
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void createReservation_shouldRejectDuplicateResources() {
        UUID equipmentId = UUID.randomUUID();

        when(bookingCatalogClient.getResource(
                ResourceType.EQUIPMENT,
                equipmentId)).thenReturn(new BookingCatalogResponse(
                        equipmentId,
                        "EQUIPMENT",
                        "Film Camera",
                        "Test camera",
                        new BigDecimal("50000"),
                        "BOOKING",
                        5,
                        null));

        ReservationCreateRequest request = new ReservationCreateRequest(
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Duplicate equipment",
                List.of(
                        new ReservationResourceRequest(
                                equipmentId,
                                ResourceType.EQUIPMENT,
                                1),
                        new ReservationResourceRequest(
                                equipmentId,
                                ResourceType.EQUIPMENT,
                                2)));

        assertThrows(
                IllegalArgumentException.class,
                () -> reservationService.createReservation(request));

        verify(bookingCatalogClient).getResource(
                ResourceType.EQUIPMENT,
                equipmentId);

        verifyNoMoreInteractions(bookingCatalogClient);
        verifyNoInteractions(reservationRepository);
    }

    @Test
    void cancelReservation_shouldCancelPendingReservation() {
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation(
                photographerId,
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Pending reservation");

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.of(reservation));

        ReservationResponse response = reservationService.cancelReservation(reservationId);

        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        assertEquals(ReservationStatus.CANCELLED, response.status());
        assertEquals(photographerId, response.photographerId());

        verify(reservationRepository)
                .findByIdAndPhotographerId(reservationId, photographerId);
        verifyNoInteractions(bookingCatalogClient);
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void cancelReservation_shouldCancelConfirmedReservation() {
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation(
                photographerId,
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Confirmed reservation");

        reservation.changeStatus(ReservationStatus.CONFIRMED);

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.of(reservation));

        ReservationResponse response = reservationService.cancelReservation(reservationId);

        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        assertEquals(ReservationStatus.CANCELLED, response.status());

        verify(reservationRepository)
                .findByIdAndPhotographerId(reservationId, photographerId);
        verifyNoInteractions(bookingCatalogClient);
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void cancelReservation_shouldRejectAlreadyCancelledReservation() {
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation(
                photographerId,
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Cancelled reservation");

        reservation.changeStatus(ReservationStatus.CANCELLED);

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.of(reservation));

        assertThrows(
                IllegalStateException.class,
                () -> reservationService.cancelReservation(reservationId));

        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());

        verify(reservationRepository)
                .findByIdAndPhotographerId(reservationId, photographerId);
        verifyNoInteractions(bookingCatalogClient);
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void cancelReservation_shouldRejectCompletedReservation() {
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation(
                photographerId,
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Completed reservation");

        reservation.changeStatus(ReservationStatus.COMPLETED);

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.of(reservation));

        assertThrows(
                IllegalStateException.class,
                () -> reservationService.cancelReservation(reservationId));

        assertEquals(ReservationStatus.COMPLETED, reservation.getStatus());

        verify(reservationRepository)
                .findByIdAndPhotographerId(reservationId, photographerId);
        verifyNoInteractions(bookingCatalogClient);
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void cancelReservation_shouldRejectRejectedReservation() {
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation(
                photographerId,
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Rejected reservation");

        reservation.changeStatus(ReservationStatus.REJECTED);

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.of(reservation));

        assertThrows(
                IllegalStateException.class,
                () -> reservationService.cancelReservation(reservationId));

        assertEquals(ReservationStatus.REJECTED, reservation.getStatus());

        verify(reservationRepository)
                .findByIdAndPhotographerId(reservationId, photographerId);
        verifyNoInteractions(bookingCatalogClient);
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void getReservationById_shouldRejectReservationOwnedByAnotherPhotographer() {
        UUID reservationId = UUID.randomUUID();

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> reservationService.getReservationById(reservationId));

        verify(reservationRepository)
                .findByIdAndPhotographerId(reservationId, photographerId);

        verifyNoInteractions(bookingCatalogClient);
    }

    @Test
    void getMyReservations_shouldReturnPhotographerReservationsWithPagination() {
        Pageable pageable = PageRequest.of(0, 10);

        Reservation firstReservation = new Reservation(
                photographerId,
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "First reservation");

        Reservation secondReservation = new Reservation(
                photographerId,
                Instant.parse("2026-12-11T08:00:00Z"),
                Instant.parse("2026-12-11T09:00:00Z"),
                "Second reservation");

        Page<Reservation> reservationPage = new PageImpl<>(
                List.of(firstReservation, secondReservation),
                pageable,
                2);

        when(reservationRepository.findAllByPhotographerId(
                photographerId,
                pageable)).thenReturn(reservationPage);

        Page<ReservationResponse> result = reservationService.getMyReservations(pageable);

        assertEquals(2, result.getContent().size());
        assertEquals(2, result.getTotalElements());
        assertEquals(1, result.getTotalPages());
        assertEquals(0, result.getNumber());
        assertEquals(10, result.getSize());

        assertEquals("First reservation", result.getContent().get(0).notes());
        assertEquals("Second reservation", result.getContent().get(1).notes());

        verify(reservationRepository).findAllByPhotographerId(
                photographerId,
                pageable);

        verifyNoInteractions(bookingCatalogClient);
    }

    @Test
    void getMyReservations_shouldReturnEmptyPageWhenNoReservationsExist() {
        Pageable pageable = PageRequest.of(0, 10);

        Page<Reservation> emptyPage = Page.empty(pageable);

        when(reservationRepository.findAllByPhotographerId(
                photographerId,
                pageable)).thenReturn(emptyPage);

        Page<ReservationResponse> result = reservationService.getMyReservations(pageable);

        assertTrue(result.getContent().isEmpty());
        assertEquals(0, result.getTotalElements());
        assertEquals(0, result.getTotalPages());
        assertEquals(0, result.getNumber());

        verify(reservationRepository).findAllByPhotographerId(
                photographerId,
                pageable);

        verifyNoInteractions(bookingCatalogClient);
    }

    @Test
    void updateReservation_shouldRejectReservationOwnedByAnotherPhotographer() {
        UUID reservationId = UUID.randomUUID();

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.empty());

        ReservationUpdateRequest request = new ReservationUpdateRequest(
                Instant.parse("2026-12-10T10:00:00Z"),
                Instant.parse("2026-12-10T11:00:00Z"),
                "Updated reservation",
                List.of(
                        new ReservationResourceRequest(
                                UUID.randomUUID(),
                                ResourceType.CREATIVE_SPACE,
                                1)));

        assertThrows(
                ResourceNotFoundException.class,
                () -> reservationService.updateReservation(
                        reservationId,
                        request));

        verify(reservationRepository).findByIdAndPhotographerId(
                reservationId,
                photographerId);

        verifyNoInteractions(bookingCatalogClient);
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void getReservationById_shouldRejectNotFound() {
        UUID reservationId = UUID.randomUUID();

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> reservationService.getReservationById(reservationId));

        verify(reservationRepository).findByIdAndPhotographerId(
                reservationId,
                photographerId);

        verifyNoInteractions(bookingCatalogClient);
    }

    @Test
    void updateReservation_shouldUpdateReservationAndRecalculateTotalAmount()
            throws Exception {

        UUID reservationId = UUID.randomUUID();
        UUID oldResourceId = UUID.randomUUID();
        UUID newSpaceId = UUID.randomUUID();
        UUID newEquipmentId = UUID.randomUUID();

        Instant oldStartTime = Instant.parse("2026-12-10T08:00:00Z");
        Instant oldEndTime = Instant.parse("2026-12-10T09:00:00Z");

        Reservation reservation = new Reservation(
                photographerId,
                oldStartTime,
                oldEndTime,
                "Original notes");

        java.lang.reflect.Field idField = Reservation.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(reservation, reservationId);

        reservation.addResource(new ReservationResource(
                oldResourceId,
                ResourceType.EQUIPMENT,
                1,
                new BigDecimal("30000")));

        reservation.recalculateTotalAmount();

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.of(reservation));

        when(bookingCatalogClient.getResource(ResourceType.CREATIVE_SPACE, newSpaceId))
                .thenReturn(new BookingCatalogResponse(
                        newSpaceId,
                        "CREATIVE_SPACE",
                        "Updated Studio",
                        "Studio description",
                        new BigDecimal("100000"),
                        "HOUR",
                        1,
                        null));

        when(bookingCatalogClient.getResource(ResourceType.EQUIPMENT, newEquipmentId))
                .thenReturn(new BookingCatalogResponse(
                        newEquipmentId,
                        "EQUIPMENT",
                        "Updated Camera",
                        "Camera description",
                        new BigDecimal("50000"),
                        "BOOKING",
                        2,
                        null));

        Instant newStartTime = Instant.parse("2026-12-10T10:00:00Z");
        Instant newEndTime = Instant.parse("2026-12-10T11:30:00Z");

        ReservationUpdateRequest request = new ReservationUpdateRequest(
                newStartTime,
                newEndTime,
                "Updated notes",
                List.of(
                        new ReservationResourceRequest(
                                newSpaceId,
                                ResourceType.CREATIVE_SPACE,
                                1),
                        new ReservationResourceRequest(
                                newEquipmentId,
                                ResourceType.EQUIPMENT,
                                2)));

        ReservationResponse response = reservationService.updateReservation(
                reservationId,
                request);

        assertEquals(reservationId, response.id());
        assertEquals(photographerId, response.photographerId());
        assertEquals(ReservationStatus.PENDING, response.status());
        assertEquals(newStartTime, response.startTime());
        assertEquals(newEndTime, response.endTime());
        assertEquals("Updated notes", response.notes());

        assertEquals(new BigDecimal("250000.00"), response.totalAmount());
        assertEquals(2, response.resources().size());

        assertEquals(newSpaceId, response.resources().get(0).resourceId());
        assertEquals(new BigDecimal("100000"), response.resources().get(0).unitPrice());
        assertEquals(new BigDecimal("150000.00"), response.resources().get(0).subtotal());

        assertEquals(newEquipmentId, response.resources().get(1).resourceId());
        assertEquals(new BigDecimal("50000"), response.resources().get(1).unitPrice());
        assertEquals(new BigDecimal("100000.00"), response.resources().get(1).subtotal());

        verify(reservationRepository).findByIdAndPhotographerId(
                reservationId,
                photographerId);

        verify(bookingCatalogClient).getResource(ResourceType.CREATIVE_SPACE, newSpaceId);
        verify(bookingCatalogClient).getResource(ResourceType.EQUIPMENT, newEquipmentId);
        verify(bookingCatalogClient, org.mockito.Mockito.times(2)).checkAvailability(any(), any(), any(), any());
        verifyNoMoreInteractions(bookingCatalogClient);

        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void updateReservation_shouldRejectInvalidSchedule() {
        UUID reservationId = UUID.randomUUID();
        UUID oldResourceId = UUID.randomUUID();

        Instant oldStartTime = Instant.parse("2026-12-10T08:00:00Z");
        Instant oldEndTime = Instant.parse("2026-12-10T09:00:00Z");

        Reservation reservation = new Reservation(
                photographerId,
                oldStartTime,
                oldEndTime,
                "Original notes");

        reservation.addResource(new ReservationResource(
                oldResourceId,
                ResourceType.EQUIPMENT,
                1,
                new BigDecimal("30000")));

        reservation.recalculateTotalAmount();

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.of(reservation));

        ReservationUpdateRequest request = new ReservationUpdateRequest(
                oldStartTime,
                oldStartTime,
                "Updated notes",
                List.of(
                        new ReservationResourceRequest(
                                UUID.randomUUID(),
                                ResourceType.CREATIVE_SPACE,
                                1)));

        assertThrows(
                IllegalArgumentException.class,
                () -> reservationService.updateReservation(
                        reservationId,
                        request));

        assertEquals(oldStartTime, reservation.getStartTime());
        assertEquals(oldEndTime, reservation.getEndTime());
        assertEquals("Original notes", reservation.getNotes());
        assertEquals(1, reservation.getResources().size());
        assertEquals(oldResourceId, reservation.getResources().get(0).getResourceId());

        verify(reservationRepository).findByIdAndPhotographerId(
                reservationId,
                photographerId);

        verifyNoInteractions(bookingCatalogClient);
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void updateReservation_shouldRejectDuplicateResources() {
        UUID reservationId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();

        Reservation reservation = new Reservation(
                photographerId,
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Original notes");

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.of(reservation));

        ReservationUpdateRequest request = new ReservationUpdateRequest(
                Instant.parse("2026-12-10T10:00:00Z"),
                Instant.parse("2026-12-10T11:00:00Z"),
                "Updated notes",
                List.of(
                        new ReservationResourceRequest(
                                resourceId,
                                ResourceType.EQUIPMENT,
                                1),
                        new ReservationResourceRequest(
                                resourceId,
                                ResourceType.EQUIPMENT,
                                2)));

        when(bookingCatalogClient.getResource(ResourceType.EQUIPMENT, resourceId))
                .thenReturn(new BookingCatalogResponse(
                        resourceId,
                        "EQUIPMENT",
                        "Camera",
                        "Camera description",
                        new BigDecimal("50000"),
                        "BOOKING",
                        5,
                        null));

        assertThrows(
                IllegalArgumentException.class,
                () -> reservationService.updateReservation(reservationId, request));

        assertEquals("Original notes", reservation.getNotes());
        assertEquals(0, reservation.getResources().size());

        verify(bookingCatalogClient).getResource(ResourceType.EQUIPMENT, resourceId);
        verifyNoMoreInteractions(bookingCatalogClient);
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void updateReservation_shouldRejectMismatchedCatalogResourceType() {
        UUID reservationId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();

        Reservation reservation = new Reservation(
                photographerId,
                Instant.parse("2026-12-10T08:00:00Z"),
                Instant.parse("2026-12-10T09:00:00Z"),
                "Original notes");

        when(reservationRepository.findByIdAndPhotographerId(
                reservationId,
                photographerId)).thenReturn(java.util.Optional.of(reservation));

        ReservationUpdateRequest request = new ReservationUpdateRequest(
                Instant.parse("2026-12-10T10:00:00Z"),
                Instant.parse("2026-12-10T11:00:00Z"),
                "Updated notes",
                List.of(new ReservationResourceRequest(
                        resourceId,
                        ResourceType.EQUIPMENT,
                        1)));

        when(bookingCatalogClient.getResource(ResourceType.EQUIPMENT, resourceId))
                .thenReturn(new BookingCatalogResponse(
                        resourceId,
                        "CREATIVE_SPACE",
                        "Studio",
                        "Studio description",
                        new BigDecimal("100000"),
                        "HOUR",
                        1,
                        null));

        assertThrows(
                IllegalArgumentException.class,
                () -> reservationService.updateReservation(reservationId, request));

        assertEquals("Original notes", reservation.getNotes());
        assertEquals(0, reservation.getResources().size());

        verify(bookingCatalogClient).getResource(ResourceType.EQUIPMENT, resourceId);
        verifyNoMoreInteractions(bookingCatalogClient);
        verify(reservationRepository, never()).save(any(Reservation.class));
    }
}