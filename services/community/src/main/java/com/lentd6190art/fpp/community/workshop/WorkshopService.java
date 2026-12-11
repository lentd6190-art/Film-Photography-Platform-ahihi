package com.lentd6190art.fpp.community.workshop;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class WorkshopService {

        private final WorkshopRepository workshopRepository;
        private final WorkshopRegistrationRepository registrationRepository;

        public WorkshopService(
                        WorkshopRepository workshopRepository,
                        WorkshopRegistrationRepository registrationRepository) {
                this.workshopRepository = workshopRepository;
                this.registrationRepository = registrationRepository;
        }

        public Page<WorkshopResponse> getScheduledWorkshops(Pageable pageable) {
                return workshopRepository.findByStatus(WorkshopStatus.SCHEDULED, pageable)
                                .map(this::toResponse);
        }

        public WorkshopResponse getWorkshop(UUID id, UUID userId, boolean admin) {
                Workshop workshop = getWorkshopOrThrow(id);

                if (workshop.getStatus() != WorkshopStatus.SCHEDULED
                                && !admin
                                && (userId == null || !workshop.getOrganizerId().equals(userId))) {
                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Workshop not found");
                }

                return toResponse(workshop);
        }

        public Page<WorkshopResponse> getMyWorkshops(UUID organizerId, Pageable pageable) {
                return workshopRepository.findByOrganizerId(organizerId, pageable)
                                .map(this::toResponse);
        }

        @Transactional
        public WorkshopResponse createWorkshop(UUID organizerId, WorkshopRequest request) {
                validateRequest(request);

                Workshop workshop = new Workshop();
                workshop.setOrganizerId(organizerId);
                applyRequest(workshop, request);

                return toResponse(workshopRepository.save(workshop));
        }

        @Transactional
        public WorkshopResponse updateWorkshop(
                        UUID id,
                        UUID userId,
                        boolean admin,
                        WorkshopRequest request) {
                validateRequest(request);

                Workshop workshop = workshopRepository.findByIdForUpdate(id)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Workshop not found"));
                verifyOrganizer(workshop, userId, admin);

                long registered = registrationRepository.countByWorkshopIdAndStatus(
                                id, WorkshopRegistrationStatus.REGISTERED);

                if (request.capacity() < registered) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Capacity cannot be lower than current registrations");
                }

                if (workshop.getStatus() != WorkshopStatus.SCHEDULED) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Only scheduled workshops can be updated");
                }

                applyRequest(workshop, request);
                return toResponse(workshopRepository.save(workshop));
        }

        @Transactional
        public WorkshopResponse updateStatus(
                        UUID id,
                        UUID userId,
                        boolean admin,
                        WorkshopStatus status) {
                Workshop workshop = workshopRepository.findByIdForUpdate(id)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Workshop not found"));
                verifyOrganizer(workshop, userId, admin);

                if (status == null) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST, "Status is required");
                }

                if (workshop.getStatus() == WorkshopStatus.COMPLETED
                                || workshop.getStatus() == WorkshopStatus.CANCELLED) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT, "Workshop is already closed");
                }

                if (status == WorkshopStatus.COMPLETED
                                && workshop.getEndTime().isAfter(Instant.now())) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Workshop cannot be completed before its end time");
                }

                workshop.setStatus(status);
                return toResponse(workshopRepository.save(workshop));
        }

        @Transactional
        public RegistrationResponse register(UUID workshopId, UUID userId) {
                Workshop workshop = workshopRepository.findByIdForUpdate(workshopId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Workshop not found"));

                if (workshop.getStatus() != WorkshopStatus.SCHEDULED
                                || !workshop.getStartTime().isAfter(Instant.now())) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT, "Workshop is not open for registration");
                }

                WorkshopRegistrationId id = new WorkshopRegistrationId(workshopId, userId);

                WorkshopRegistration registration = registrationRepository.findById(id)
                                .orElse(null);

                if (registration != null
                                && registration.getStatus() == WorkshopRegistrationStatus.REGISTERED) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT, "Already registered");
                }

                long registered = registrationRepository.countByWorkshopIdAndStatus(
                                workshopId, WorkshopRegistrationStatus.REGISTERED);

                if (registered >= workshop.getCapacity()) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT, "Workshop is full");
                }

                if (registration == null) {
                        registration = new WorkshopRegistration(workshopId, userId);
                } else {
                        registration.setStatus(WorkshopRegistrationStatus.REGISTERED);
                }

                return toRegistrationResponse(registrationRepository.save(registration));
        }

        @Transactional
        public RegistrationResponse cancelRegistration(UUID workshopId, UUID userId) {
                Workshop workshop = workshopRepository.findByIdForUpdate(workshopId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Workshop not found"));

                if (workshop.getStatus() != WorkshopStatus.SCHEDULED) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Registration can no longer be cancelled");
                }

                WorkshopRegistration registration = registrationRepository
                                .findByWorkshopIdAndUserId(workshopId, userId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Registration not found"));

                if (registration.getStatus() != WorkshopRegistrationStatus.REGISTERED) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT, "Registration is not active");
                }

                registration.setStatus(WorkshopRegistrationStatus.CANCELLED);
                return toRegistrationResponse(registrationRepository.save(registration));
        }

        public List<RegistrationResponse> getMyRegistrations(UUID userId) {
                return registrationRepository.findByUserIdOrderByRegisteredAtDesc(userId)
                                .stream()
                                .map(this::toRegistrationResponse)
                                .toList();
        }

        public List<RegistrationResponse> getWorkshopRegistrations(
                        UUID workshopId,
                        UUID userId,
                        boolean admin) {
                Workshop workshop = getWorkshopOrThrow(workshopId);
                verifyOrganizer(workshop, userId, admin);

                return registrationRepository
                                .findByWorkshopIdOrderByRegisteredAtAsc(workshopId)
                                .stream()
                                .map(this::toRegistrationResponse)
                                .toList();
        }

        private void applyRequest(Workshop workshop, WorkshopRequest request) {
                workshop.setTitle(request.title().trim());
                workshop.setDescription(request.description());
                workshop.setStartTime(request.startTime());
                workshop.setEndTime(request.endTime());
                workshop.setCapacity(request.capacity());
                workshop.setInstructor(request.instructor());
                workshop.setLocation(request.location());
        }

        private void validateRequest(WorkshopRequest request) {
                if (request == null
                                || request.title() == null
                                || request.title().isBlank()
                                || request.title().trim().length() > 250
                                || request.capacity() == null
                                || request.capacity() <= 0
                                || request.startTime() == null
                                || request.endTime() == null
                                || !request.startTime().isAfter(Instant.now())
                                || !request.endTime().isAfter(request.startTime())
                                || (request.instructor() != null
                                                && request.instructor().length() > 200)
                                || (request.location() != null
                                                && request.location().length() > 250)) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST, "Invalid workshop details");
                }
        }

        private Workshop getWorkshopOrThrow(UUID id) {
                return workshopRepository.findById(id)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Workshop not found"));
        }

        private void verifyOrganizer(Workshop workshop, UUID userId, boolean admin) {
                if (!admin && !workshop.getOrganizerId().equals(userId)) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN, "Not allowed to manage this workshop");
                }
        }

        private WorkshopResponse toResponse(Workshop workshop) {
                long registered = registrationRepository.countByWorkshopIdAndStatus(
                                workshop.getId(), WorkshopRegistrationStatus.REGISTERED);

                return new WorkshopResponse(
                                workshop.getId(),
                                workshop.getOrganizerId(),
                                workshop.getTitle(),
                                workshop.getDescription(),
                                workshop.getStartTime(),
                                workshop.getEndTime(),
                                workshop.getCapacity(),
                                (int) registered,
                                workshop.getStatus(),
                                workshop.getInstructor(),
                                workshop.getLocation(),
                                workshop.getCreatedAt(),
                                workshop.getUpdatedAt());
        }

        private RegistrationResponse toRegistrationResponse(
                        WorkshopRegistration registration) {
                return new RegistrationResponse(
                                registration.getWorkshopId(),
                                registration.getUserId(),
                                registration.getStatus(),
                                registration.getRegisteredAt());
        }

        public record WorkshopRequest(
                        String title,
                        String description,
                        Instant startTime,
                        Instant endTime,
                        Integer capacity,
                        String instructor,
                        String location) {
        }

        public record WorkshopStatusRequest(WorkshopStatus status) {
        }

        public record WorkshopResponse(
                        UUID id,
                        UUID organizerId,
                        String title,
                        String description,
                        Instant startTime,
                        Instant endTime,
                        Integer capacity,
                        Integer registeredCount,
                        WorkshopStatus status,
                        String instructor,
                        String location,
                        Instant createdAt,
                        Instant updatedAt) {
        }

        public record RegistrationResponse(
                        UUID workshopId,
                        UUID userId,
                        WorkshopRegistrationStatus status,
                        Instant registeredAt) {
        }
}