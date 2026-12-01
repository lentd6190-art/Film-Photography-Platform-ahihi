
package com.lentd6190art.fpp.resource.service;

import com.lentd6190art.fpp.resource.config.ProviderAuthenticationDetails;
import com.lentd6190art.fpp.resource.dto.request.MaintenanceRecordRequest;
import com.lentd6190art.fpp.resource.dto.request.MaintenanceStatusUpdateRequest;
import com.lentd6190art.fpp.resource.dto.response.MaintenanceRecordResponse;
import com.lentd6190art.fpp.resource.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.resource.model.MaintenanceRecord;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.repository.CreativeSpaceRepository;
import com.lentd6190art.fpp.resource.repository.EquipmentRepository;
import com.lentd6190art.fpp.resource.repository.MaintenanceRecordRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MaintenanceServiceTest {

    private CreativeSpaceRepository creativeSpaceRepository;
    private EquipmentRepository equipmentRepository;
    private MaintenanceRecordRepository maintenanceRecordRepository;

    private MaintenanceService maintenanceService;
    private Authentication authentication;

    private final UUID providerId = UUID.randomUUID();
    private final UUID equipmentId = UUID.randomUUID();
    private final UUID creativeSpaceId = UUID.randomUUID();
    private final UUID maintenanceId = UUID.randomUUID();

    private final OffsetDateTime scheduledAt =
            OffsetDateTime.parse("2026-11-30T09:00:00+07:00");

    private final OffsetDateTime scheduledEndAt =
            OffsetDateTime.parse("2026-11-30T11:00:00+07:00");

    @BeforeEach
    void setUp() {
        creativeSpaceRepository = mock(CreativeSpaceRepository.class);
        equipmentRepository = mock(EquipmentRepository.class);
        maintenanceRecordRepository = mock(MaintenanceRecordRepository.class);

        maintenanceService = new MaintenanceService(
                creativeSpaceRepository,
                equipmentRepository,
                maintenanceRecordRepository
        );

        authentication = mock(Authentication.class);

        when(authentication.getDetails())
                .thenReturn(new ProviderAuthenticationDetails(providerId));

        // Simulate persistence and populate the creation timestamp.
        when(maintenanceRecordRepository.save(any(MaintenanceRecord.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
    }

    // =========================================================
    // CREATE MAINTENANCE
    // =========================================================

    @Test
    void createMaintenance_whenEquipmentBelongsToProvider_createsRecord() {

        var equipment = mock(com.lentd6190art.fpp.resource.model.Equipment.class);

        when(equipment.getId()).thenReturn(equipmentId);

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.of(equipment));

        MaintenanceRecordResponse response =
                maintenanceService.createMaintenance(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        createRequest(),
                        authentication
                );

        assertNotNull(response);
        assertEquals(equipmentId, response.equipmentId());
        assertNull(response.creativeSpaceId());
        assertEquals("SCHEDULED", response.status());
        assertEquals("Regular inspection", response.reason());

        verify(maintenanceRecordRepository).save(any(MaintenanceRecord.class));
    }

    @Test
    void createMaintenance_whenCreativeSpaceBelongsToProvider_createsRecord() {

        var creativeSpace = mock(com.lentd6190art.fpp.resource.model.CreativeSpace.class);

        when(creativeSpace.getId()).thenReturn(creativeSpaceId);

        when(creativeSpaceRepository.findByIdAndProviderId(
                creativeSpaceId,
                providerId
        )).thenReturn(Optional.of(creativeSpace));

        MaintenanceRecordResponse response =
                maintenanceService.createMaintenance(
                        ResourceType.CREATIVE_SPACE,
                        creativeSpaceId,
                        createRequest(),
                        authentication
                );

        assertNotNull(response);
        assertEquals(creativeSpaceId, response.creativeSpaceId());
        assertNull(response.equipmentId());
        assertEquals("SCHEDULED", response.status());

        verify(maintenanceRecordRepository).save(any(MaintenanceRecord.class));
    }

    @Test
    void createMaintenance_whenResourceDoesNotBelongToProvider_throwsNotFound() {

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> maintenanceService.createMaintenance(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        createRequest(),
                        authentication
                )
        );

        verify(maintenanceRecordRepository, never())
                .save(any(MaintenanceRecord.class));
    }

    @Test
    void createMaintenance_whenEndTimeIsBeforeStartTime_throwsException() {

        MaintenanceRecordRequest request = new MaintenanceRecordRequest(
                "Routine maintenance",
                "Equipment inspection",
                scheduledAt,
                scheduledAt.minusHours(1),
                "Regular inspection",
                BigDecimal.valueOf(100)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> maintenanceService.createMaintenance(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        request,
                        authentication
                )
        );

        verifyNoInteractions(equipmentRepository);
        verify(maintenanceRecordRepository, never())
                .save(any(MaintenanceRecord.class));
    }

    // =========================================================
    // UPDATE MAINTENANCE STATUS
    // =========================================================

    @Test
    void updateMaintenanceStatus_whenStatusIsCompleted_setsCompletionTime() {

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.of(mock(
                com.lentd6190art.fpp.resource.model.Equipment.class
        )));

        MaintenanceRecord record = createExistingEquipmentRecord();
        record.setStatus("IN_PROGRESS");

        when(maintenanceRecordRepository.findById(maintenanceId))
                .thenReturn(Optional.of(record));

        MaintenanceRecordResponse response =
                maintenanceService.updateMaintenanceStatus(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        maintenanceId,
                        new MaintenanceStatusUpdateRequest("COMPLETED"),
                        authentication
                );

        assertEquals("COMPLETED", response.status());
        assertNotNull(response.completedAt());

        verify(maintenanceRecordRepository).save(record);
    }

    @Test
    void updateMaintenanceStatus_whenRecordBelongsToAnotherResource_throwsNotFound() {

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.of(mock(
                com.lentd6190art.fpp.resource.model.Equipment.class
        )));

        MaintenanceRecord record = createExistingEquipmentRecord();
        record.setEquipmentId(UUID.randomUUID());

        when(maintenanceRecordRepository.findById(maintenanceId))
                .thenReturn(Optional.of(record));

        assertThrows(
                ResourceNotFoundException.class,
                () -> maintenanceService.updateMaintenanceStatus(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        maintenanceId,
                        new MaintenanceStatusUpdateRequest("IN_PROGRESS"),
                        authentication
                )
        );

        verify(maintenanceRecordRepository, never())
                .save(any(MaintenanceRecord.class));
    }


        @Test
        void updateMaintenanceStatus_whenScheduledChangesToInProgress_updatesSuccessfully() {
        when(equipmentRepository.findByIdAndProviderId(equipmentId, providerId))
                .thenReturn(Optional.of(mock(
                        com.lentd6190art.fpp.resource.model.Equipment.class
                )));

        MaintenanceRecord record = createExistingEquipmentRecord();

        when(maintenanceRecordRepository.findById(maintenanceId))
                .thenReturn(Optional.of(record));

        MaintenanceRecordResponse response =
                maintenanceService.updateMaintenanceStatus(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        maintenanceId,
                        new MaintenanceStatusUpdateRequest("IN_PROGRESS"),
                        authentication
                );

        assertEquals("IN_PROGRESS", response.status());
        assertNull(response.completedAt());
        verify(maintenanceRecordRepository).save(record);
        }

        @Test
        void updateMaintenanceStatus_whenScheduledChangesToCancelled_updatesSuccessfully() {
        when(equipmentRepository.findByIdAndProviderId(equipmentId, providerId))
                .thenReturn(Optional.of(mock(
                        com.lentd6190art.fpp.resource.model.Equipment.class
                )));

        MaintenanceRecord record = createExistingEquipmentRecord();

        when(maintenanceRecordRepository.findById(maintenanceId))
                .thenReturn(Optional.of(record));

        MaintenanceRecordResponse response =
                maintenanceService.updateMaintenanceStatus(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        maintenanceId,
                        new MaintenanceStatusUpdateRequest("CANCELLED"),
                        authentication
                );

        assertEquals("CANCELLED", response.status());
        assertNull(response.completedAt());
        verify(maintenanceRecordRepository).save(record);
        }

        @Test
        void updateMaintenanceStatus_whenCompletedChangesToInProgress_throwsException() {
        when(equipmentRepository.findByIdAndProviderId(equipmentId, providerId))
                .thenReturn(Optional.of(mock(
                        com.lentd6190art.fpp.resource.model.Equipment.class
                )));

        MaintenanceRecord record = createExistingEquipmentRecord();
        record.setStatus("COMPLETED");
        OffsetDateTime completedAt = scheduledEndAt.plusMinutes(30);
        record.setCompletedAt(completedAt);

        when(maintenanceRecordRepository.findById(maintenanceId))
                .thenReturn(Optional.of(record));

        assertThrows(
                IllegalArgumentException.class,
                () -> maintenanceService.updateMaintenanceStatus(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        maintenanceId,
                        new MaintenanceStatusUpdateRequest("IN_PROGRESS"),
                        authentication
                )
        );

        assertEquals("COMPLETED", record.getStatus());
        assertEquals(completedAt, record.getCompletedAt());

        verify(maintenanceRecordRepository, never())
                .save(any(MaintenanceRecord.class));
        }

        @Test
        void updateMaintenanceStatus_whenCancelledChangesToScheduled_throwsException() {
        when(equipmentRepository.findByIdAndProviderId(equipmentId, providerId))
                .thenReturn(Optional.of(mock(
                        com.lentd6190art.fpp.resource.model.Equipment.class
                )));

        MaintenanceRecord record = createExistingEquipmentRecord();
        record.setStatus("CANCELLED");

        when(maintenanceRecordRepository.findById(maintenanceId))
                .thenReturn(Optional.of(record));

        assertThrows(
                IllegalArgumentException.class,
                () -> maintenanceService.updateMaintenanceStatus(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        maintenanceId,
                        new MaintenanceStatusUpdateRequest("SCHEDULED"),
                        authentication
                )
        );

        assertEquals("CANCELLED", record.getStatus());

        verify(maintenanceRecordRepository, never())
                .save(any(MaintenanceRecord.class));
        }

        @Test
        void updateMaintenanceStatus_whenScheduledChangesDirectlyToCompleted_throwsException() {
        when(equipmentRepository.findByIdAndProviderId(equipmentId, providerId))
                .thenReturn(Optional.of(mock(
                        com.lentd6190art.fpp.resource.model.Equipment.class
                )));

        MaintenanceRecord record = createExistingEquipmentRecord();

        when(maintenanceRecordRepository.findById(maintenanceId))
                .thenReturn(Optional.of(record));

        assertThrows(
                IllegalArgumentException.class,
                () -> maintenanceService.updateMaintenanceStatus(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        maintenanceId,
                        new MaintenanceStatusUpdateRequest("COMPLETED"),
                        authentication
                )
        );

        verify(maintenanceRecordRepository, never())
                .save(any(MaintenanceRecord.class));
        }


    // =========================================================
    // MAINTENANCE HISTORY
    // =========================================================

    @Test
    void getMaintenanceHistory_whenEquipmentBelongsToProvider_returnsHistory() {

        when(equipmentRepository.findByIdAndProviderId(
                equipmentId,
                providerId
        )).thenReturn(Optional.of(mock(
                com.lentd6190art.fpp.resource.model.Equipment.class
        )));

        MaintenanceRecord record = createExistingEquipmentRecord();

        when(maintenanceRecordRepository
                .findAllByEquipmentIdOrderByScheduledAtDesc(equipmentId))
                .thenReturn(List.of(record));

        List<MaintenanceRecordResponse> history =
                maintenanceService.getMaintenanceHistory(
                        ResourceType.EQUIPMENT,
                        equipmentId,
                        authentication
                );

        assertEquals(1, history.size());
        assertEquals(equipmentId, history.get(0).equipmentId());
        assertEquals("SCHEDULED", history.get(0).status());

        verify(maintenanceRecordRepository)
                .findAllByEquipmentIdOrderByScheduledAtDesc(equipmentId);
    }

    // =========================================================
    // TEST HELPERS
    // =========================================================

    private MaintenanceRecordRequest createRequest() {
        return new MaintenanceRecordRequest(
                "Routine maintenance",
                "Equipment inspection",
                scheduledAt,
                scheduledEndAt,
                "Regular inspection",
                BigDecimal.valueOf(100)
        );
    }

    private MaintenanceRecord createExistingEquipmentRecord() {
        MaintenanceRecord record = new MaintenanceRecord();

        record.setEquipmentId(equipmentId);
        record.setCreativeSpaceId(null);
        record.setMaintenanceType("Routine maintenance");
        record.setDescription("Equipment inspection");
        record.setScheduledAt(scheduledAt);
        record.setScheduledEndAt(scheduledEndAt);
        record.setReason("Regular inspection");
        record.setCost(BigDecimal.valueOf(100));
        record.setStatus("SCHEDULED");

        return record;
    }
}
