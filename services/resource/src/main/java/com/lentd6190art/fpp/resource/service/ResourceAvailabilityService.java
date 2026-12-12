
package com.lentd6190art.fpp.resource.service;

import com.lentd6190art.fpp.resource.config.ProviderAuthenticationDetails;
import com.lentd6190art.fpp.resource.dto.request.ResourceAvailabilityRequest;
import com.lentd6190art.fpp.resource.dto.response.ResourceAvailabilityResponse;
import com.lentd6190art.fpp.resource.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.resource.model.CreativeSpace;
import com.lentd6190art.fpp.resource.model.Equipment;
import com.lentd6190art.fpp.resource.model.ResourceAvailability;
import com.lentd6190art.fpp.resource.model.enums.AvailabilityStatus;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.repository.CreativeSpaceRepository;
import com.lentd6190art.fpp.resource.repository.EquipmentRepository;
import com.lentd6190art.fpp.resource.repository.MaintenanceRecordRepository;
import com.lentd6190art.fpp.resource.repository.ResourceAvailabilityRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class ResourceAvailabilityService {

    private static final String AVAILABLE = "AVAILABLE";
    private static final String BLOCKED = "BLOCKED";

    private static final List<String> ACTIVE_MAINTENANCE_STATUSES =
            List.of("SCHEDULED", "IN_PROGRESS");

    private final CreativeSpaceRepository creativeSpaceRepository;
    private final EquipmentRepository equipmentRepository;
    private final ResourceAvailabilityRepository availabilityRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;

    public ResourceAvailabilityService(
            CreativeSpaceRepository creativeSpaceRepository,
            EquipmentRepository equipmentRepository,
            ResourceAvailabilityRepository availabilityRepository,
            MaintenanceRecordRepository maintenanceRecordRepository) {

        this.creativeSpaceRepository = creativeSpaceRepository;
        this.equipmentRepository = equipmentRepository;
        this.availabilityRepository = availabilityRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
    }

    // =========================================================
    // GET AVAILABILITY PERIODS
    // =========================================================

    @Transactional(readOnly = true)
    public List<ResourceAvailabilityResponse> getAvailability(
            ResourceType resourceType,
            UUID resourceId,
            Authentication authentication) {

        validateResourceType(resourceType);
        validateResourceId(resourceId);

        UUID providerId = getProviderId(authentication);

        return switch (resourceType) {
            case CREATIVE_SPACE -> {
                findOwnedCreativeSpace(resourceId, providerId);

                yield availabilityRepository
                        .findAllByCreativeSpaceIdOrderByStartTimeAsc(resourceId)
                        .stream()
                        .map(this::toResponse)
                        .toList();
            }

            case EQUIPMENT -> {
                findOwnedEquipment(resourceId, providerId);

                yield availabilityRepository
                        .findAllByEquipmentIdOrderByStartTimeAsc(resourceId)
                        .stream()
                        .map(this::toResponse)
                        .toList();
            }

            default -> throw new IllegalArgumentException(
                    "Availability is only supported for creative spaces and equipment");
        };
    }

    // =========================================================
    // CREATE AVAILABILITY PERIOD
    // =========================================================

    public ResourceAvailabilityResponse createAvailability(
            ResourceType resourceType,
            UUID resourceId,
            ResourceAvailabilityRequest request,
            Authentication authentication) {

        validateResourceType(resourceType);
        validateResourceId(resourceId);
        validateRequest(request);

        UUID providerId = getProviderId(authentication);

        validateOwnedResource(resourceType, resourceId, providerId);

        validateNoSameStatusOverlap(
                resourceType,
                resourceId,
                request.startTime(),
                request.endTime(),
                request.status(),
                null);

        ResourceAvailability availability = new ResourceAvailability();

        assignResource(availability, resourceType, resourceId);

        availability.setStartTime(request.startTime());
        availability.setEndTime(request.endTime());
        availability.setStatus(normalizeStatus(request.status()));
        availability.setNotes(normalizeNotes(request.notes()));

        return toResponse(availabilityRepository.save(availability));
    }

    // =========================================================
    // UPDATE AVAILABILITY PERIOD
    // =========================================================

    public ResourceAvailabilityResponse updateAvailability(
            ResourceType resourceType,
            UUID resourceId,
            UUID periodId,
            ResourceAvailabilityRequest request,
            Authentication authentication) {

        validateResourceType(resourceType);
        validateResourceId(resourceId);

        if (periodId == null) {
            throw new IllegalArgumentException(
                    "Availability period ID is required");
        }

        validateRequest(request);

        UUID providerId = getProviderId(authentication);

        validateOwnedResource(resourceType, resourceId, providerId);

        ResourceAvailability availability = findOwnedAvailability(
                resourceType,
                resourceId,
                periodId);

        validateNoSameStatusOverlap(
                resourceType,
                resourceId,
                request.startTime(),
                request.endTime(),
                request.status(),
                periodId);

        availability.setStartTime(request.startTime());
        availability.setEndTime(request.endTime());
        availability.setStatus(normalizeStatus(request.status()));
        availability.setNotes(normalizeNotes(request.notes()));

        return toResponse(availabilityRepository.save(availability));
    }

    // =========================================================
    // DELETE AVAILABILITY PERIOD / UNBLOCK
    // =========================================================

    public void deleteAvailability(
            ResourceType resourceType,
            UUID resourceId,
            UUID periodId,
            Authentication authentication) {

        validateResourceType(resourceType);
        validateResourceId(resourceId);

        if (periodId == null) {
            throw new IllegalArgumentException(
                    "Availability period ID is required");
        }

        UUID providerId = getProviderId(authentication);

        validateOwnedResource(resourceType, resourceId, providerId);

        ResourceAvailability availability = findOwnedAvailability(
                resourceType,
                resourceId,
                periodId);

        availabilityRepository.delete(availability);
    }

    // =========================================================
    // CHECK RESOURCE AVAILABILITY
    // =========================================================

    @Transactional(readOnly = true)
        public boolean isAvailable(
                ResourceType resourceType,
                UUID resourceId,
                OffsetDateTime startTime,
                OffsetDateTime endTime,
                Authentication authentication) {

        validateResourceType(resourceType);
        validateResourceId(resourceId);
        validateTimeRange(startTime, endTime);

        UUID providerId = getProviderId(authentication);

        return switch (resourceType) {
                case CREATIVE_SPACE -> isCreativeSpaceAvailable(
                        findOwnedCreativeSpace(resourceId, providerId),
                        resourceId, startTime, endTime);

                case EQUIPMENT -> isEquipmentAvailable(
                        findOwnedEquipment(resourceId, providerId),
                        resourceId, startTime, endTime);

                default -> throw new IllegalArgumentException(
                        "Availability is only supported for creative spaces and equipment");
        };
        }

        @Transactional(readOnly = true)
        public boolean isAvailableForBooking(
                ResourceType resourceType,
                UUID resourceId,
                OffsetDateTime startTime,
                OffsetDateTime endTime) {

        validateResourceType(resourceType);
        validateResourceId(resourceId);
        validateTimeRange(startTime, endTime);

        return switch (resourceType) {
                case CREATIVE_SPACE -> isCreativeSpaceAvailable(
                        creativeSpaceRepository.findById(resourceId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                        "Creative space not found: " + resourceId)),
                        resourceId, startTime, endTime);

                case EQUIPMENT -> isEquipmentAvailable(
                        equipmentRepository.findById(resourceId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                        "Equipment not found: " + resourceId)),
                        resourceId, startTime, endTime);

                default -> throw new IllegalArgumentException(
                        "Availability is only supported for creative spaces and equipment");
        };
        }

        private boolean isCreativeSpaceAvailable(
                CreativeSpace space,
                UUID resourceId,
                OffsetDateTime startTime,
                OffsetDateTime endTime) {

        if (!isCreativeSpaceActive(space)
                || !isWithinOperatingHours(
                        space.getOperatingHours(), startTime, endTime)) {
                return false;
        }

        List<ResourceAvailability> periods =
                availabilityRepository.findOverlappingCreativeSpaceAvailability(
                        resourceId, startTime, endTime);

        return isCoveredByAvailablePeriods(periods, startTime, endTime)
                && !hasBlockedPeriod(periods)
                && !hasOverlappingCreativeSpaceMaintenance(
                        resourceId, startTime, endTime);
        }

        private boolean isEquipmentAvailable(
                Equipment equipment,
                UUID resourceId,
                OffsetDateTime startTime,
                OffsetDateTime endTime) {

        if (!isEquipmentActive(equipment)) {
                return false;
        }

        List<ResourceAvailability> periods =
                availabilityRepository.findOverlappingEquipmentAvailability(
                        resourceId, startTime, endTime);

        return isCoveredByAvailablePeriods(periods, startTime, endTime)
                && !hasBlockedPeriod(periods)
                && !hasOverlappingEquipmentMaintenance(
                        resourceId, startTime, endTime);
        }

    // =========================================================
    // RESOURCE OWNERSHIP
    // =========================================================

    private UUID getProviderId(Authentication authentication) {

        if (authentication == null) {
            throw new AccessDeniedException(
                    "Authenticated provider access is required");
        }

        if (!(authentication.getDetails()
                instanceof ProviderAuthenticationDetails details)
                || details.providerId() == null) {

            throw new AccessDeniedException(
                    "Approved provider identity is required");
        }

        return details.providerId();
    }

    private CreativeSpace findOwnedCreativeSpace(
            UUID resourceId,
            UUID providerId) {

        return creativeSpaceRepository
                .findByIdAndProviderId(resourceId, providerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Creative space not found: " + resourceId));
    }

    private Equipment findOwnedEquipment(
            UUID resourceId,
            UUID providerId) {

        return equipmentRepository
                .findByIdAndProviderId(resourceId, providerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Equipment not found: " + resourceId));
    }

    private void validateOwnedResource(
            ResourceType resourceType,
            UUID resourceId,
            UUID providerId) {

        switch (resourceType) {
            case CREATIVE_SPACE ->
                    findOwnedCreativeSpace(resourceId, providerId);

            case EQUIPMENT ->
                    findOwnedEquipment(resourceId, providerId);

            default -> throw new IllegalArgumentException(
                    "Availability is only supported for creative spaces and equipment");
        }
    }

    // =========================================================
    // AVAILABILITY PERIOD OWNERSHIP
    // =========================================================

    private ResourceAvailability findOwnedAvailability(
            ResourceType resourceType,
            UUID resourceId,
            UUID periodId) {

        ResourceAvailability availability = availabilityRepository
                .findById(periodId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Availability period not found: " + periodId));

        boolean belongsToResource = switch (resourceType) {
            case CREATIVE_SPACE ->
                    resourceId.equals(availability.getCreativeSpaceId());

            case EQUIPMENT ->
                    resourceId.equals(availability.getEquipmentId());

            default -> false;
        };

        if (!belongsToResource) {
            throw new ResourceNotFoundException(
                    "Availability period not found: " + periodId);
        }

        return availability;
    }

    // =========================================================
    // PERIOD VALIDATION
    // =========================================================

    private void validateRequest(ResourceAvailabilityRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Availability request must not be null");
        }

        validateTimeRange(request.startTime(), request.endTime());

        normalizeStatus(request.status());

        if (request.notes() != null && request.notes().length() > 2000) {
            throw new IllegalArgumentException(
                    "Availability notes must not exceed 2000 characters");
        }
    }

    private void validateTimeRange(
            OffsetDateTime startTime,
            OffsetDateTime endTime) {

        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException(
                    "Start time and end time are required");
        }

        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException(
                    "End time must be after start time");
        }
    }

    private String normalizeStatus(String status) {

        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException(
                    "Availability status is required");
        }

        String normalized = status.trim().toUpperCase(Locale.ROOT);

        if (!AVAILABLE.equals(normalized)
                && !BLOCKED.equals(normalized)) {

            throw new IllegalArgumentException(
                    "Availability status must be AVAILABLE or BLOCKED");
        }

        return normalized;
    }

    private String normalizeNotes(String notes) {
        return notes == null || notes.isBlank()
                ? null
                : notes.trim();
    }

    private void validateResourceType(ResourceType resourceType) {

        if (resourceType == null) {
            throw new IllegalArgumentException(
                    "Resource type is required");
        }

        if (resourceType != ResourceType.CREATIVE_SPACE
                && resourceType != ResourceType.EQUIPMENT) {

            throw new IllegalArgumentException(
                    "Availability is only supported for creative spaces and equipment");
        }
    }

    private void validateResourceId(UUID resourceId) {

        if (resourceId == null) {
            throw new IllegalArgumentException(
                    "Resource ID is required");
        }
    }

    private void assignResource(
            ResourceAvailability availability,
            ResourceType resourceType,
            UUID resourceId) {

        switch (resourceType) {
            case CREATIVE_SPACE ->
                    availability.setCreativeSpaceId(resourceId);

            case EQUIPMENT ->
                    availability.setEquipmentId(resourceId);

            default -> throw new IllegalArgumentException(
                    "Unsupported resource type");
        }
    }

    // =========================================================
    // OVERLAPPING PERIOD VALIDATION
    // =========================================================

    private void validateNoSameStatusOverlap(
            ResourceType resourceType,
            UUID resourceId,
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            String status,
            UUID excludedPeriodId) {

        List<ResourceAvailability> overlappingPeriods =
                switch (resourceType) {
                    case CREATIVE_SPACE ->
                            availabilityRepository
                                    .findOverlappingCreativeSpaceAvailability(
                                            resourceId,
                                            startTime,
                                            endTime);

                    case EQUIPMENT ->
                            availabilityRepository
                                    .findOverlappingEquipmentAvailability(
                                            resourceId,
                                            startTime,
                                            endTime);

                    default -> throw new IllegalArgumentException(
                            "Unsupported resource type");
                };

        String normalizedStatus = normalizeStatus(status);

        boolean conflict = overlappingPeriods.stream()
                .anyMatch(existing ->
                        !existing.getId().equals(excludedPeriodId)
                                && normalizedStatus.equals(existing.getStatus()));

        if (conflict) {
            throw new IllegalArgumentException(
                    "An overlapping availability period with the same status already exists");
        }
    }

    // =========================================================
    // RESOURCE STATUS VALIDATION
    // =========================================================

    private boolean isCreativeSpaceActive(CreativeSpace creativeSpace) {

        return "ACTIVE".equalsIgnoreCase(creativeSpace.getStatus())
                && creativeSpace.getAvailabilityStatus()
                        == AvailabilityStatus.AVAILABLE;
    }

    private boolean isEquipmentActive(Equipment equipment) {

        return AVAILABLE.equalsIgnoreCase(equipment.getStatus());
    }

    // =========================================================
    // CREATIVE SPACE OPERATING HOURS
    // =========================================================

    private boolean isWithinOperatingHours(
            Map<String, Object> operatingHours,
            OffsetDateTime startTime,
            OffsetDateTime endTime) {

        if (operatingHours == null || operatingHours.isEmpty()) {
            return false;
        }

        LocalDateTime requestStart = startTime.toLocalDateTime();
        LocalDateTime requestEnd = endTime.toLocalDateTime();

        LocalDate currentDate = requestStart.toLocalDate();

        while (currentDate.atStartOfDay().isBefore(requestEnd)) {

            DayOfWeek dayOfWeek = currentDate.getDayOfWeek();

            String dayKey = dayOfWeek.getDisplayName(
                    TextStyle.FULL,
                    Locale.ENGLISH
            ).toLowerCase(Locale.ROOT);

            Object configuredHours = operatingHours.get(dayKey);

            if (!(configuredHours instanceof String hours)
                    || hours.isBlank()) {
                return false;
            }

            String[] parts = hours.trim().split("-", -1);

            if (parts.length != 2) {
                throw new IllegalArgumentException(
                        "Invalid operating hours for " + dayKey
                                + ". Expected format: HH:mm-HH:mm");
            }

            LocalTime openingTime;
            LocalTime closingTime;

            try {
                openingTime = LocalTime.parse(parts[0].trim());
                closingTime = LocalTime.parse(parts[1].trim());
            } catch (DateTimeParseException exception) {
                throw new IllegalArgumentException(
                        "Invalid operating hours for " + dayKey
                                + ". Expected format: HH:mm-HH:mm");
            }

            if (!closingTime.isAfter(openingTime)) {
                throw new IllegalArgumentException(
                        "Closing time must be after opening time for "
                                + dayKey);
            }

            LocalDateTime dailyOpening = currentDate.atTime(openingTime);
            LocalDateTime dailyClosing = currentDate.atTime(closingTime);

            LocalDateTime nextDayStart = currentDate.plusDays(1).atStartOfDay();

            LocalDateTime segmentStart =
                    requestStart.isAfter(currentDate.atStartOfDay())
                            ? requestStart
                            : currentDate.atStartOfDay();

            LocalDateTime segmentEnd =
                    requestEnd.isBefore(nextDayStart)
                            ? requestEnd
                            : nextDayStart;

            if (segmentStart.isBefore(segmentEnd)) {

                if (segmentStart.isBefore(dailyOpening)
                        || segmentEnd.isAfter(dailyClosing)) {
                    return false;
                }
            }

            currentDate = currentDate.plusDays(1);
        }

        return true;
    }

    // =========================================================
    // AVAILABLE PERIOD COVERAGE
    // =========================================================

    private boolean isCoveredByAvailablePeriods(
            List<ResourceAvailability> periods,
            OffsetDateTime requestedStart,
            OffsetDateTime requestedEnd) {

        OffsetDateTime coverageEnd = requestedStart;

        for (ResourceAvailability period : periods) {

            if (!AVAILABLE.equals(period.getStatus())) {
                continue;
            }

            if (period.getStartTime().isAfter(coverageEnd)) {
                return false;
            }

            if (period.getEndTime().isAfter(coverageEnd)) {
                coverageEnd = period.getEndTime();
            }

            if (!coverageEnd.isBefore(requestedEnd)) {
                return true;
            }
        }

        return false;
    }

    private boolean hasBlockedPeriod(
            List<ResourceAvailability> periods) {

        return periods.stream()
                .anyMatch(period -> BLOCKED.equals(period.getStatus()));
    }

    // =========================================================
    // MAINTENANCE VALIDATION
    // =========================================================

    private boolean hasOverlappingEquipmentMaintenance(
            UUID equipmentId,
            OffsetDateTime startTime,
            OffsetDateTime endTime) {

        return !maintenanceRecordRepository
                .findOverlappingEquipmentMaintenance(
                        equipmentId,
                        ACTIVE_MAINTENANCE_STATUSES,
                        startTime,
                        endTime)
                .isEmpty();
    }

    private boolean hasOverlappingCreativeSpaceMaintenance(
            UUID creativeSpaceId,
            OffsetDateTime startTime,
            OffsetDateTime endTime) {

        return !maintenanceRecordRepository
                .findOverlappingCreativeSpaceMaintenance(
                        creativeSpaceId,
                        ACTIVE_MAINTENANCE_STATUSES,
                        startTime,
                        endTime)
                .isEmpty();
    }

    // =========================================================
    // RESPONSE MAPPING
    // =========================================================

    private ResourceAvailabilityResponse toResponse(
            ResourceAvailability availability) {

        return new ResourceAvailabilityResponse(
                availability.getId(),
                availability.getCreativeSpaceId(),
                availability.getEquipmentId(),
                availability.getStartTime(),
                availability.getEndTime(),
                availability.getStatus(),
                availability.getNotes(),
                availability.getCreatedAt()
        );
    }
}
