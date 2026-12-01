
package com.lentd6190art.fpp.resource.service;

import com.lentd6190art.fpp.resource.config.ProviderAuthenticationDetails;
import com.lentd6190art.fpp.resource.dto.request.MaintenanceRecordRequest;
import com.lentd6190art.fpp.resource.dto.request.MaintenanceStatusUpdateRequest;
import com.lentd6190art.fpp.resource.dto.response.MaintenanceRecordResponse;
import com.lentd6190art.fpp.resource.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.resource.model.CreativeSpace;
import com.lentd6190art.fpp.resource.model.Equipment;
import com.lentd6190art.fpp.resource.model.MaintenanceRecord;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.repository.CreativeSpaceRepository;
import com.lentd6190art.fpp.resource.repository.EquipmentRepository;
import com.lentd6190art.fpp.resource.repository.MaintenanceRecordRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class MaintenanceService {

    private static final Set<String> VALID_STATUSES = Set.of(
            "SCHEDULED",
            "IN_PROGRESS",
            "COMPLETED",
            "CANCELLED"
    );

    private static final Map<String, Set<String>> ALLOWED_TRANSITIONS = Map.of(
        "SCHEDULED", Set.of("IN_PROGRESS", "CANCELLED"),
        "IN_PROGRESS", Set.of("COMPLETED", "CANCELLED"),
        "COMPLETED", Set.of(),
        "CANCELLED", Set.of()
    );

    private final CreativeSpaceRepository creativeSpaceRepository;
    private final EquipmentRepository equipmentRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;

    public MaintenanceService(
            CreativeSpaceRepository creativeSpaceRepository,
            EquipmentRepository equipmentRepository,
            MaintenanceRecordRepository maintenanceRecordRepository) {
        this.creativeSpaceRepository = creativeSpaceRepository;
        this.equipmentRepository = equipmentRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
    }

    // ==================== CREATE MAINTENANCE ====================

    public MaintenanceRecordResponse createMaintenance(
            ResourceType resourceType,
            UUID resourceId,
            MaintenanceRecordRequest request,
            Authentication authentication) {

        validateResourceIdentifier(resourceType, resourceId);
        validateMaintenanceRequest(request);

        UUID providerId = getProviderId(authentication);

        MaintenanceRecord record = new MaintenanceRecord();

        // Verify ownership and associate the maintenance record
        // with exactly one reusable resource.
        switch (resourceType) {
            case CREATIVE_SPACE -> {
                CreativeSpace space = creativeSpaceRepository
                        .findByIdAndProviderId(resourceId, providerId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Creative space not found: " + resourceId));

                record.setCreativeSpaceId(space.getId());
                record.setEquipmentId(null);
            }

            case EQUIPMENT -> {
                Equipment equipment = equipmentRepository
                        .findByIdAndProviderId(resourceId, providerId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Equipment not found: " + resourceId));

                record.setEquipmentId(equipment.getId());
                record.setCreativeSpaceId(null);
            }

            case CONSUMABLE -> throw new IllegalArgumentException(
                    "Maintenance is only supported for creative spaces and equipment");
        }

        record.setMaintenanceType(request.maintenanceType().trim());
        record.setDescription(request.description());
        record.setScheduledAt(request.scheduledAt());
        record.setScheduledEndAt(request.scheduledEndAt());
        record.setReason(request.reason().trim());
        record.setCost(request.cost());
        record.setStatus("SCHEDULED");
        record.setCompletedAt(null);

        MaintenanceRecord saved = maintenanceRecordRepository.save(record);

        return toResponse(saved);
    }

    // ==================== UPDATE MAINTENANCE STATUS ====================

    public MaintenanceRecordResponse updateMaintenanceStatus(
            ResourceType resourceType,
            UUID resourceId,
            UUID maintenanceId,
            MaintenanceStatusUpdateRequest request,
            Authentication authentication) {

        validateResourceIdentifier(resourceType, resourceId);

        if (maintenanceId == null) {
            throw new IllegalArgumentException("Maintenance ID is required");
        }

        if (request == null || request.status() == null
                || request.status().isBlank()) {
            throw new IllegalArgumentException("Maintenance status is required");
        }

        UUID providerId = getProviderId(authentication);

        // Verify that the requested resource belongs to the provider.
        verifyResourceOwnership(resourceType, resourceId, providerId);

        MaintenanceRecord record = maintenanceRecordRepository
                .findById(maintenanceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Maintenance record not found: " + maintenanceId));

        // Prevent updating a maintenance record through another resource's URL.
        verifyRecordOwnership(record, resourceType, resourceId);

        String newStatus = request.status().trim().toUpperCase(Locale.ROOT);

        if (!VALID_STATUSES.contains(newStatus)) {
            throw new IllegalArgumentException(
                    "Invalid maintenance status. Allowed values: "
                            + VALID_STATUSES);
        }

        String currentStatus = record.getStatus();

        if (currentStatus == null
                || !ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of())
                        .contains(newStatus)) {
            throw new IllegalArgumentException(
                    "Cannot change maintenance status from "
                            + currentStatus + " to " + newStatus);
        }

        record.setStatus(newStatus);

        // Completion time is controlled by the service.
        if ("COMPLETED".equals(newStatus)) {
            record.setCompletedAt(OffsetDateTime.now());
        } else {
            record.setCompletedAt(null);
        }

        MaintenanceRecord updated = maintenanceRecordRepository.save(record);

        return toResponse(updated);
    }

    // ==================== GET MAINTENANCE HISTORY ====================

    @Transactional(readOnly = true)
    public List<MaintenanceRecordResponse> getMaintenanceHistory(
            ResourceType resourceType,
            UUID resourceId,
            Authentication authentication) {

        validateResourceIdentifier(resourceType, resourceId);

        UUID providerId = getProviderId(authentication);

        verifyResourceOwnership(resourceType, resourceId, providerId);

        List<MaintenanceRecord> records = switch (resourceType) {
            case CREATIVE_SPACE ->
                    maintenanceRecordRepository
                            .findAllByCreativeSpaceIdOrderByScheduledAtDesc(resourceId);

            case EQUIPMENT ->
                    maintenanceRecordRepository
                            .findAllByEquipmentIdOrderByScheduledAtDesc(resourceId);

            case CONSUMABLE -> throw new IllegalArgumentException(
                    "Maintenance is only supported for creative spaces and equipment");
        };

        return records.stream()
                .map(this::toResponse)
                .toList();
    }

    // ==================== RESOURCE OWNERSHIP ====================

    private void verifyResourceOwnership(
            ResourceType resourceType,
            UUID resourceId,
            UUID providerId) {

        switch (resourceType) {
            case CREATIVE_SPACE -> creativeSpaceRepository
                    .findByIdAndProviderId(resourceId, providerId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Creative space not found: " + resourceId));

            case EQUIPMENT -> equipmentRepository
                    .findByIdAndProviderId(resourceId, providerId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Equipment not found: " + resourceId));

            case CONSUMABLE -> throw new IllegalArgumentException(
                    "Maintenance is only supported for creative spaces and equipment");
        }
    }

    private void verifyRecordOwnership(
            MaintenanceRecord record,
            ResourceType resourceType,
            UUID resourceId) {

        boolean belongsToResource = switch (resourceType) {
            case CREATIVE_SPACE ->
                    resourceId.equals(record.getCreativeSpaceId());

            case EQUIPMENT ->
                    resourceId.equals(record.getEquipmentId());

            case CONSUMABLE -> false;
        };

        if (!belongsToResource) {
            throw new ResourceNotFoundException(
                    "Maintenance record not found for the specified resource");
        }
    }

    // ==================== VALIDATION ====================

    private void validateResourceIdentifier(
            ResourceType resourceType,
            UUID resourceId) {

        if (resourceType == null) {
            throw new IllegalArgumentException("Resource type is required");
        }

        if (resourceId == null) {
            throw new IllegalArgumentException("Resource ID is required");
        }

        if (resourceType == ResourceType.CONSUMABLE) {
            throw new IllegalArgumentException(
                    "Maintenance is only supported for creative spaces and equipment");
        }
    }

    private void validateMaintenanceRequest(MaintenanceRecordRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request must not be null");
        }

        if (request.maintenanceType() == null
                || request.maintenanceType().isBlank()) {
            throw new IllegalArgumentException("Maintenance type is required");
        }

        if (request.maintenanceType().trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Maintenance type must not exceed 100 characters");
        }

        if (request.scheduledAt() == null) {
            throw new IllegalArgumentException(
                    "Maintenance start time is required");
        }

        if (request.scheduledEndAt() != null
                && !request.scheduledEndAt().isAfter(request.scheduledAt())) {
            throw new IllegalArgumentException(
                    "Maintenance end time must be after start time");
        }

        if (request.reason() == null || request.reason().isBlank()) {
            throw new IllegalArgumentException("Maintenance reason is required");
        }

        if (request.cost() == null
                || request.cost().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Maintenance cost must not be negative");
        }
    }

    // ==================== AUTHENTICATION ====================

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

    // ==================== ENTITY TO RESPONSE ====================

    private MaintenanceRecordResponse toResponse(MaintenanceRecord record) {
        return new MaintenanceRecordResponse(
                record.getId(),
                record.getEquipmentId(),
                record.getCreativeSpaceId(),
                record.getMaintenanceType(),
                record.getDescription(),
                record.getScheduledAt(),
                record.getScheduledEndAt(),
                record.getCompletedAt(),
                record.getStatus(),
                record.getReason(),
                record.getCost(),
                record.getCreatedAt()
        );
    }
}
