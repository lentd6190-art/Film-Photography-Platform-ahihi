package com.lentd6190art.fpp.resource.service;

import com.lentd6190art.fpp.resource.config.ProviderAuthenticationDetails;
import com.lentd6190art.fpp.resource.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.resource.model.CreativeSpace;
import com.lentd6190art.fpp.resource.model.Equipment;
import com.lentd6190art.fpp.resource.model.MaintenanceRecord;
import com.lentd6190art.fpp.resource.model.ResourceAvailability;
import com.lentd6190art.fpp.resource.model.enums.AvailabilityStatus;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.repository.CreativeSpaceRepository;
import com.lentd6190art.fpp.resource.repository.EquipmentRepository;
import com.lentd6190art.fpp.resource.repository.MaintenanceRecordRepository;
import com.lentd6190art.fpp.resource.repository.ResourceAvailabilityRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ResourceAvailabilityServiceTest {

    private CreativeSpaceRepository creativeSpaceRepository;
    private EquipmentRepository equipmentRepository;
    private ResourceAvailabilityRepository availabilityRepository;
    private MaintenanceRecordRepository maintenanceRecordRepository;

    private ResourceAvailabilityService resourceAvailabilityService;

    private Authentication authentication;

    private final UUID providerId = UUID.randomUUID();
    private final UUID equipmentId = UUID.randomUUID();
    private final UUID creativeSpaceId = UUID.randomUUID();

    private final OffsetDateTime startTime =
            OffsetDateTime.parse("2026-11-30T09:00:00+07:00");

    private final OffsetDateTime endTime =
            OffsetDateTime.parse("2026-11-30T11:00:00+07:00");

    @BeforeEach
    void setUp() {

        creativeSpaceRepository = mock(CreativeSpaceRepository.class);
        equipmentRepository = mock(EquipmentRepository.class);
        availabilityRepository = mock(ResourceAvailabilityRepository.class);
        maintenanceRecordRepository = mock(MaintenanceRecordRepository.class);

        resourceAvailabilityService = new ResourceAvailabilityService(
                creativeSpaceRepository,
                equipmentRepository,
                availabilityRepository,
                maintenanceRecordRepository
        );

        authentication = mock(Authentication.class);

        when(authentication.getDetails())
                .thenReturn(new ProviderAuthenticationDetails(providerId));
    }

    // =========================================================
    // EQUIPMENT AVAILABILITY
    // =========================================================

    @Test
    void isAvailable_whenEquipmentHasCompleteAvailablePeriod_returnsTrue() {

        Equipment equipment = mock(Equipment.class);

        when(equipment.getStatus()).thenReturn("AVAILABLE");

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.of(equipment));

        ResourceAvailability period = createPeriod(
                startTime.minusHours(1),
                endTime.plusHours(1),
                "AVAILABLE"
        );

        when(availabilityRepository.findOverlappingEquipmentAvailability(
                equipmentId,
                startTime,
                endTime
        )).thenReturn(List.of(period));

        when(maintenanceRecordRepository.findOverlappingEquipmentMaintenance(
                eq(equipmentId),
                anyList(),
                eq(startTime),
                eq(endTime)
        )).thenReturn(List.of());

        boolean result = resourceAvailabilityService.isAvailable(
                ResourceType.EQUIPMENT,
                equipmentId,
                startTime,
                endTime,
                authentication
        );

        assertTrue(result);

        verify(equipmentRepository).findByIdAndProviderId(
                equipmentId,
                providerId
        );
    }

    @Test
    void isAvailable_whenEquipmentHasNoAvailablePeriod_returnsFalse() {

        Equipment equipment = mock(Equipment.class);

        when(equipment.getStatus()).thenReturn("AVAILABLE");

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.of(equipment));

        when(availabilityRepository.findOverlappingEquipmentAvailability(
                equipmentId,
                startTime,
                endTime
        )).thenReturn(List.of());

        boolean result = resourceAvailabilityService.isAvailable(
                ResourceType.EQUIPMENT,
                equipmentId,
                startTime,
                endTime,
                authentication
        );

        assertFalse(result);

        verifyNoInteractions(maintenanceRecordRepository);
    }

    @Test
    void isAvailable_whenAvailablePeriodsDoNotCoverEntireRequest_returnsFalse() {

        Equipment equipment = mock(Equipment.class);

        when(equipment.getStatus()).thenReturn("AVAILABLE");

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.of(equipment));

        ResourceAvailability period = createPeriod(
                startTime,
                endTime.minusMinutes(30),
                "AVAILABLE"
        );

        when(availabilityRepository.findOverlappingEquipmentAvailability(
                equipmentId,
                startTime,
                endTime
        )).thenReturn(List.of(period));

        boolean result = resourceAvailabilityService.isAvailable(
                ResourceType.EQUIPMENT,
                equipmentId,
                startTime,
                endTime,
                authentication
        );

        assertFalse(result);
    }

    @Test
    void isAvailable_whenBlockedPeriodOverlapsRequest_returnsFalse() {

        Equipment equipment = mock(Equipment.class);

        when(equipment.getStatus()).thenReturn("AVAILABLE");

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.of(equipment));

        ResourceAvailability availablePeriod = createPeriod(
                startTime.minusHours(1),
                endTime.plusHours(1),
                "AVAILABLE"
        );

        ResourceAvailability blockedPeriod = createPeriod(
                startTime.plusMinutes(30),
                endTime.minusMinutes(30),
                "BLOCKED"
        );

        when(availabilityRepository.findOverlappingEquipmentAvailability(
                equipmentId,
                startTime,
                endTime
        )).thenReturn(List.of(availablePeriod, blockedPeriod));

        boolean result = resourceAvailabilityService.isAvailable(
                ResourceType.EQUIPMENT,
                equipmentId,
                startTime,
                endTime,
                authentication
        );

        assertFalse(result);

        verifyNoInteractions(maintenanceRecordRepository);
    }

    @Test
    void isAvailable_whenActiveMaintenanceOverlapsRequest_returnsFalse() {

        Equipment equipment = mock(Equipment.class);

        when(equipment.getStatus()).thenReturn("AVAILABLE");

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.of(equipment));

        ResourceAvailability availablePeriod = createPeriod(
                startTime.minusHours(1),
                endTime.plusHours(1),
                "AVAILABLE"
        );

        when(availabilityRepository.findOverlappingEquipmentAvailability(
                equipmentId,
                startTime,
                endTime
        )).thenReturn(List.of(availablePeriod));

        when(maintenanceRecordRepository.findOverlappingEquipmentMaintenance(
                eq(equipmentId),
                anyList(),
                eq(startTime),
                eq(endTime)
        )).thenReturn(List.of(mock(MaintenanceRecord.class)));

        boolean result = resourceAvailabilityService.isAvailable(
                ResourceType.EQUIPMENT,
                equipmentId,
                startTime,
                endTime,
                authentication
        );

        assertFalse(result);
    }

    @Test
    void isAvailable_whenEquipmentIsNotAvailable_returnsFalse() {

        Equipment equipment = mock(Equipment.class);

        when(equipment.getStatus()).thenReturn("MAINTENANCE");

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.of(equipment));

        boolean result = resourceAvailabilityService.isAvailable(
                ResourceType.EQUIPMENT,
                equipmentId,
                startTime,
                endTime,
                authentication
        );

        assertFalse(result);

        verifyNoInteractions(availabilityRepository);
        verifyNoInteractions(maintenanceRecordRepository);
    }

    // =========================================================
    // CREATIVE SPACE AVAILABILITY
    // =========================================================

    @Test
    void isAvailable_whenCreativeSpaceHasNoOperatingHours_returnsFalse() {

        CreativeSpace creativeSpace = mock(CreativeSpace.class);

        when(creativeSpace.getStatus()).thenReturn("ACTIVE");
        when(creativeSpace.getAvailabilityStatus())
                .thenReturn(AvailabilityStatus.AVAILABLE);
        when(creativeSpace.getOperatingHours()).thenReturn(Map.of());

        when(creativeSpaceRepository.findByIdAndProviderId(
                creativeSpaceId,
                providerId
        )).thenReturn(Optional.of(creativeSpace));

        boolean result = resourceAvailabilityService.isAvailable(
                ResourceType.CREATIVE_SPACE,
                creativeSpaceId,
                startTime,
                endTime,
                authentication
        );

        assertFalse(result);

        verifyNoInteractions(availabilityRepository);
        verifyNoInteractions(maintenanceRecordRepository);
    }

    @Test
    void isAvailable_whenCreativeSpaceIsWithinOperatingHours_returnsTrue() {

        CreativeSpace creativeSpace = mock(CreativeSpace.class);

        when(creativeSpace.getStatus()).thenReturn("ACTIVE");
        when(creativeSpace.getAvailabilityStatus())
                .thenReturn(AvailabilityStatus.AVAILABLE);

        when(creativeSpace.getOperatingHours()).thenReturn(
                Map.of("monday", "08:00-18:00")
        );

        when(creativeSpaceRepository.findByIdAndProviderId(
                creativeSpaceId,
                providerId
        )).thenReturn(Optional.of(creativeSpace));

        ResourceAvailability availablePeriod = createPeriod(
                startTime.minusHours(1),
                endTime.plusHours(1),
                "AVAILABLE"
        );

        when(availabilityRepository.findOverlappingCreativeSpaceAvailability(
                creativeSpaceId,
                startTime,
                endTime
        )).thenReturn(List.of(availablePeriod));

        when(maintenanceRecordRepository.findOverlappingCreativeSpaceMaintenance(
                eq(creativeSpaceId),
                anyList(),
                eq(startTime),
                eq(endTime)
        )).thenReturn(List.of());

        boolean result = resourceAvailabilityService.isAvailable(
                ResourceType.CREATIVE_SPACE,
                creativeSpaceId,
                startTime,
                endTime,
                authentication
        );

        assertTrue(result);
    }

    @Test
    void isAvailable_whenCreativeSpaceOperatingHoursAreMalformed_throwsException() {

        CreativeSpace creativeSpace = mock(CreativeSpace.class);

        when(creativeSpace.getStatus()).thenReturn("ACTIVE");
        when(creativeSpace.getAvailabilityStatus())
                .thenReturn(AvailabilityStatus.AVAILABLE);

        when(creativeSpace.getOperatingHours()).thenReturn(
                Map.of("monday", "not-a-valid-time")
        );

        when(creativeSpaceRepository.findByIdAndProviderId(
                creativeSpaceId,
                providerId
        )).thenReturn(Optional.of(creativeSpace));

        assertThrows(
                IllegalArgumentException.class,
                () -> resourceAvailabilityService.isAvailable(
                        ResourceType.CREATIVE_SPACE,
                        creativeSpaceId,
                        startTime,
                        endTime,
                        authentication
                )
        );

        verifyNoInteractions(availabilityRepository);
    }

    // =========================================================
    // ADDITIONAL AVAILABILITY EDGE CASES
    // =========================================================

    @Test
    void isAvailable_whenAdjacentAvailablePeriodsCoverRequest_returnsTrue() {

        Equipment equipment = mock(Equipment.class);

        when(equipment.getStatus()).thenReturn("AVAILABLE");

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.of(equipment));

        ResourceAvailability firstPeriod = createPeriod(
                startTime.minusHours(1),
                startTime.plusHours(1),
                "AVAILABLE"
        );

        ResourceAvailability secondPeriod = createPeriod(
                startTime.plusHours(1),
                endTime.plusHours(1),
                "AVAILABLE"
        );

        when(availabilityRepository.findOverlappingEquipmentAvailability(
                equipmentId,
                startTime,
                endTime
        )).thenReturn(List.of(firstPeriod, secondPeriod));

        when(maintenanceRecordRepository.findOverlappingEquipmentMaintenance(
                eq(equipmentId),
                anyList(),
                eq(startTime),
                eq(endTime)
        )).thenReturn(List.of());

        boolean result = resourceAvailabilityService.isAvailable(
                ResourceType.EQUIPMENT,
                equipmentId,
                startTime,
                endTime,
                authentication
        );

        assertTrue(result);
    }

    @Test
    void isAvailable_whenCreativeSpaceRequestExceedsOperatingHours_returnsFalse() {

        CreativeSpace creativeSpace = mock(CreativeSpace.class);

        when(creativeSpace.getStatus()).thenReturn("ACTIVE");
        when(creativeSpace.getAvailabilityStatus())
                .thenReturn(AvailabilityStatus.AVAILABLE);

        when(creativeSpace.getOperatingHours()).thenReturn(
                Map.of("monday", "08:00-10:00")
        );

        when(creativeSpaceRepository.findByIdAndProviderId(
                creativeSpaceId,
                providerId
        )).thenReturn(Optional.of(creativeSpace));

        boolean result = resourceAvailabilityService.isAvailable(
                ResourceType.CREATIVE_SPACE,
                creativeSpaceId,
                startTime,
                endTime,
                authentication
        );

        assertFalse(result);

        verifyNoInteractions(availabilityRepository);
        verifyNoInteractions(maintenanceRecordRepository);
    }

    @Test
    void isAvailable_whenCreativeSpaceHasOverlappingMaintenance_returnsFalse() {

        CreativeSpace creativeSpace = mock(CreativeSpace.class);

        when(creativeSpace.getStatus()).thenReturn("ACTIVE");
        when(creativeSpace.getAvailabilityStatus())
                .thenReturn(AvailabilityStatus.AVAILABLE);

        when(creativeSpace.getOperatingHours()).thenReturn(
                Map.of("monday", "08:00-18:00")
        );

        when(creativeSpaceRepository.findByIdAndProviderId(
                creativeSpaceId,
                providerId
        )).thenReturn(Optional.of(creativeSpace));

        ResourceAvailability availablePeriod = createPeriod(
                startTime.minusHours(1),
                endTime.plusHours(1),
                "AVAILABLE"
        );

        when(availabilityRepository.findOverlappingCreativeSpaceAvailability(
                creativeSpaceId,
                startTime,
                endTime
        )).thenReturn(List.of(availablePeriod));

        when(maintenanceRecordRepository.findOverlappingCreativeSpaceMaintenance(
                eq(creativeSpaceId),
                anyList(),
                eq(startTime),
                eq(endTime)
        )).thenReturn(List.of(mock(MaintenanceRecord.class)));

        boolean result = resourceAvailabilityService.isAvailable(
                ResourceType.CREATIVE_SPACE,
                creativeSpaceId,
                startTime,
                endTime,
                authentication
        );

        assertFalse(result);
    }

    // =========================================================
    // PROVIDER OWNERSHIP
    // =========================================================

    @Test
    void isAvailable_whenResourceDoesNotBelongToProvider_throwsNotFound() {

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> resourceAvailabilityService.isAvailable(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        startTime,
                        endTime,
                        authentication
                )
        );

        verifyNoInteractions(availabilityRepository);
        verifyNoInteractions(maintenanceRecordRepository);
    }

    // =========================================================
    // INVALID INPUT
    // =========================================================

    @Test
    void isAvailable_whenEndTimeIsBeforeStartTime_throwsException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> resourceAvailabilityService.isAvailable(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        endTime,
                        startTime,
                        authentication
                )
        );

        verifyNoInteractions(equipmentRepository);
    }

    // =========================================================
    // TEST HELPERS
    // =========================================================

    private ResourceAvailability createPeriod(
            OffsetDateTime start,
            OffsetDateTime end,
            String status) {

        ResourceAvailability period = new ResourceAvailability();

        period.setStartTime(start);
        period.setEndTime(end);
        period.setStatus(status);

        return period;
    }
}