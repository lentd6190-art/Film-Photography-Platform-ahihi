package com.lentd6190art.fpp.community.workshop;

import com.lentd6190art.fpp.community.moderation.ContentModerationAuditService;
import com.lentd6190art.fpp.community.moderation.ModeratedContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WorkshopServiceTest {

    private WorkshopRepository workshopRepository;
    private WorkshopRegistrationRepository registrationRepository;
    private ContentModerationAuditService auditService;
    private WorkshopService service;

    private UUID workshopId;
    private UUID organizerId;
    private UUID userId;

    @BeforeEach
    void setUp() {
        workshopRepository = mock(WorkshopRepository.class);
        registrationRepository = mock(WorkshopRegistrationRepository.class);
        auditService = mock(ContentModerationAuditService.class);

        service = new WorkshopService(
                workshopRepository,
                registrationRepository,
                auditService);

        workshopId = UUID.randomUUID();
        organizerId = UUID.randomUUID();
        userId = UUID.randomUUID();
    }

    @Test
    void getWorkshop_shouldReturnPublishedScheduledWorkshopToAnonymousUser() {
        Workshop workshop = createWorkshop(WorkshopStatus.SCHEDULED);

        when(workshopRepository.findById(workshopId)).thenReturn(Optional.of(workshop));
        when(registrationRepository.countByWorkshopIdAndStatus(
                workshopId, WorkshopRegistrationStatus.REGISTERED)).thenReturn(2L);

        WorkshopService.WorkshopResponse response = service.getWorkshop(workshopId, null, false);

        assertEquals(workshopId, response.id());
        assertEquals(WorkshopStatus.SCHEDULED, response.status());
        assertEquals(WorkshopModerationStatus.PUBLISHED, response.moderationStatus());
        assertEquals(2, response.registeredCount());
    }

    @Test
    void getWorkshop_shouldHideDraftWorkshopFromAnonymousUser() {
        Workshop workshop = createWorkshop(WorkshopStatus.SCHEDULED);
        workshop.setModerationStatus(WorkshopModerationStatus.DRAFT);

        when(workshopRepository.findById(workshopId)).thenReturn(Optional.of(workshop));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getWorkshop(workshopId, null, false));

        assertEquals(404, exception.getStatusCode().value());
        verify(registrationRepository, never()).countByWorkshopIdAndStatus(any(), any());
    }

    @Test
    void getWorkshop_shouldHideCancelledWorkshopFromOtherUsers() {
        Workshop workshop = createWorkshop(WorkshopStatus.CANCELLED);

        when(workshopRepository.findById(workshopId)).thenReturn(Optional.of(workshop));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getWorkshop(workshopId, userId, false));

        assertEquals(404, exception.getStatusCode().value());
        verify(registrationRepository, never()).countByWorkshopIdAndStatus(any(), any());
    }

    @Test
    void getWorkshop_shouldAllowOrganizerToViewCancelledWorkshop() {
        Workshop workshop = createWorkshop(WorkshopStatus.CANCELLED);

        when(workshopRepository.findById(workshopId)).thenReturn(Optional.of(workshop));
        when(registrationRepository.countByWorkshopIdAndStatus(
                workshopId, WorkshopRegistrationStatus.REGISTERED)).thenReturn(0L);

        WorkshopService.WorkshopResponse response = service.getWorkshop(workshopId, organizerId, false);

        assertEquals(WorkshopStatus.CANCELLED, response.status());
    }

    @Test
    void getWorkshop_shouldAllowAdminToViewCompletedWorkshop() {
        Workshop workshop = createWorkshop(WorkshopStatus.COMPLETED);

        when(workshopRepository.findById(workshopId)).thenReturn(Optional.of(workshop));
        when(registrationRepository.countByWorkshopIdAndStatus(
                workshopId, WorkshopRegistrationStatus.REGISTERED)).thenReturn(0L);

        WorkshopService.WorkshopResponse response = service.getWorkshop(workshopId, userId, true);

        assertEquals(WorkshopStatus.COMPLETED, response.status());
    }

    @Test
    void createWorkshop_shouldRejectPastStartTime() {
        WorkshopService.WorkshopRequest request = new WorkshopService.WorkshopRequest(
                "Film Photography Basics",
                "Introduction workshop",
                Instant.now().minusSeconds(3600),
                Instant.now().plusSeconds(3600),
                10,
                "Instructor",
                "Studio");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createWorkshop(organizerId, request));

        assertEquals(400, exception.getStatusCode().value());
        verify(workshopRepository, never()).save(any(Workshop.class));
    }

    @Test
    void updateModerationStatus_shouldAllowAdminToPublishAndRecordAudit() {
        Workshop workshop = createWorkshop(WorkshopStatus.SCHEDULED);
        workshop.setModerationStatus(WorkshopModerationStatus.DRAFT);

        when(workshopRepository.findByIdForUpdate(workshopId)).thenReturn(Optional.of(workshop));
        when(workshopRepository.save(any(Workshop.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(registrationRepository.countByWorkshopIdAndStatus(
                workshopId, WorkshopRegistrationStatus.REGISTERED)).thenReturn(0L);

        WorkshopService.WorkshopResponse response = service.updateModerationStatus(
                workshopId,
                true,
                userId,
                new WorkshopModerationStatusRequest(
                        WorkshopModerationStatus.PUBLISHED,
                        "Approved"));

        assertEquals(WorkshopModerationStatus.PUBLISHED, response.moderationStatus());
        verify(auditService).record(
                ModeratedContentType.WORKSHOP,
                workshopId,
                "DRAFT",
                "PUBLISHED",
                userId,
                "Approved");
        verify(workshopRepository).save(workshop);
    }

    @Test
    void updateModerationStatus_shouldRejectNonAdmin() {
        Workshop workshop = createWorkshop(WorkshopStatus.SCHEDULED);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateModerationStatus(
                        workshopId,
                        false,
                        userId,
                        new WorkshopModerationStatusRequest(
                                WorkshopModerationStatus.PUBLISHED,
                                "Attempt")));

        assertEquals(403, exception.getStatusCode().value());
        verify(workshopRepository, never()).findByIdForUpdate(any());
        verify(auditService, never()).record(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void updateModerationStatus_shouldNotCreateDuplicateAuditWhenStatusUnchanged() {
        Workshop workshop = createWorkshop(WorkshopStatus.SCHEDULED);

        when(workshopRepository.findByIdForUpdate(workshopId)).thenReturn(Optional.of(workshop));
        when(workshopRepository.save(any(Workshop.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(registrationRepository.countByWorkshopIdAndStatus(
                workshopId, WorkshopRegistrationStatus.REGISTERED)).thenReturn(0L);

        service.updateModerationStatus(
                workshopId,
                true,
                userId,
                new WorkshopModerationStatusRequest(
                        WorkshopModerationStatus.PUBLISHED,
                        "Already published"));

        verify(auditService, never()).record(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void register_shouldRejectDraftWorkshop() {
        Workshop workshop = createWorkshop(WorkshopStatus.SCHEDULED);
        workshop.setModerationStatus(WorkshopModerationStatus.DRAFT);

        when(workshopRepository.findByIdForUpdate(workshopId)).thenReturn(Optional.of(workshop));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.register(workshopId, userId));

        assertEquals(409, exception.getStatusCode().value());
        verify(registrationRepository, never()).save(any());
    }

    @Test
    void register_shouldRejectDuplicateRegistration() {
        Workshop workshop = createWorkshop(WorkshopStatus.SCHEDULED);
        WorkshopRegistration registration = new WorkshopRegistration(workshopId, userId);

        when(workshopRepository.findByIdForUpdate(workshopId)).thenReturn(Optional.of(workshop));
        when(registrationRepository.findById(
                new WorkshopRegistrationId(workshopId, userId))).thenReturn(Optional.of(registration));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.register(workshopId, userId));

        assertEquals(409, exception.getStatusCode().value());
        verify(registrationRepository, never()).save(any());
    }

    @Test
    void register_shouldRejectWhenWorkshopIsFull() {
        Workshop workshop = createWorkshop(WorkshopStatus.SCHEDULED);

        when(workshopRepository.findByIdForUpdate(workshopId)).thenReturn(Optional.of(workshop));
        when(registrationRepository.findById(
                new WorkshopRegistrationId(workshopId, userId))).thenReturn(Optional.empty());
        when(registrationRepository.countByWorkshopIdAndStatus(
                workshopId, WorkshopRegistrationStatus.REGISTERED)).thenReturn(10L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.register(workshopId, userId));

        assertEquals(409, exception.getStatusCode().value());
        verify(registrationRepository, never()).save(any());
    }

    @Test
    void register_shouldCreateRegistrationWhenCapacityAvailable() {
        Workshop workshop = createWorkshop(WorkshopStatus.SCHEDULED);

        when(workshopRepository.findByIdForUpdate(workshopId)).thenReturn(Optional.of(workshop));
        when(registrationRepository.findById(
                new WorkshopRegistrationId(workshopId, userId))).thenReturn(Optional.empty());
        when(registrationRepository.countByWorkshopIdAndStatus(
                workshopId, WorkshopRegistrationStatus.REGISTERED)).thenReturn(2L);
        when(registrationRepository.save(any(WorkshopRegistration.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WorkshopService.RegistrationResponse response = service.register(workshopId, userId);

        assertEquals(workshopId, response.workshopId());
        assertEquals(userId, response.userId());
        assertEquals(WorkshopRegistrationStatus.REGISTERED, response.status());
        verify(workshopRepository).findByIdForUpdate(workshopId);
        verify(registrationRepository).save(any(WorkshopRegistration.class));
    }

    @Test
    void cancelRegistration_shouldMarkRegistrationAsCancelled() {
        Workshop workshop = createWorkshop(WorkshopStatus.SCHEDULED);
        WorkshopRegistration registration = new WorkshopRegistration(workshopId, userId);

        when(workshopRepository.findByIdForUpdate(workshopId)).thenReturn(Optional.of(workshop));
        when(registrationRepository.findByWorkshopIdAndUserId(
                workshopId, userId)).thenReturn(Optional.of(registration));
        when(registrationRepository.save(any(WorkshopRegistration.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WorkshopService.RegistrationResponse response = service.cancelRegistration(workshopId, userId);

        assertEquals(WorkshopRegistrationStatus.CANCELLED, response.status());
        verify(workshopRepository).findByIdForUpdate(workshopId);
        verify(registrationRepository).save(registration);
    }

    private Workshop createWorkshop(WorkshopStatus status) {
        Workshop workshop = new Workshop();

        ReflectionTestUtils.setField(workshop, "id", workshopId);

        workshop.setOrganizerId(organizerId);
        workshop.setTitle("Film Photography Workshop");
        workshop.setDescription("Workshop description");
        workshop.setStartTime(Instant.now().plusSeconds(3600));
        workshop.setEndTime(Instant.now().plusSeconds(7200));
        workshop.setCapacity(10);
        workshop.setStatus(status);
        workshop.setModerationStatus(WorkshopModerationStatus.PUBLISHED);
        workshop.setInstructor("Instructor");
        workshop.setLocation("Studio");

        return workshop;
    }
}