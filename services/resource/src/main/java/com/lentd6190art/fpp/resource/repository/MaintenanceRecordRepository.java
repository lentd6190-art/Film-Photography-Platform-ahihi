
package com.lentd6190art.fpp.resource.repository;

import com.lentd6190art.fpp.resource.model.MaintenanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface MaintenanceRecordRepository
        extends JpaRepository<MaintenanceRecord, UUID> {

    List<MaintenanceRecord> findAllByEquipmentIdOrderByScheduledAtDesc(
            UUID equipmentId
    );

    List<MaintenanceRecord> findAllByCreativeSpaceIdOrderByScheduledAtDesc(
            UUID creativeSpaceId
    );

    List<MaintenanceRecord> findAllByEquipmentIdAndStatusInOrderByScheduledAtAsc(
            UUID equipmentId,
            List<String> statuses
    );

    List<MaintenanceRecord> findAllByCreativeSpaceIdAndStatusInOrderByScheduledAtAsc(
            UUID creativeSpaceId,
            List<String> statuses
    );

    @Query("""
            SELECT m
            FROM MaintenanceRecord m
            WHERE m.equipmentId = :equipmentId
              AND m.status IN :statuses
              AND m.scheduledAt < :endTime
              AND (m.scheduledEndAt IS NULL OR m.scheduledEndAt > :startTime)
            ORDER BY m.scheduledAt ASC
            """)
    List<MaintenanceRecord> findOverlappingEquipmentMaintenance(
            @Param("equipmentId") UUID equipmentId,
            @Param("statuses") List<String> statuses,
            @Param("startTime") OffsetDateTime startTime,
            @Param("endTime") OffsetDateTime endTime
    );

    @Query("""
            SELECT m
            FROM MaintenanceRecord m
            WHERE m.creativeSpaceId = :creativeSpaceId
              AND m.status IN :statuses
              AND m.scheduledAt < :endTime
              AND (m.scheduledEndAt IS NULL OR m.scheduledEndAt > :startTime)
            ORDER BY m.scheduledAt ASC
            """)
    List<MaintenanceRecord> findOverlappingCreativeSpaceMaintenance(
            @Param("creativeSpaceId") UUID creativeSpaceId,
            @Param("statuses") List<String> statuses,
            @Param("startTime") OffsetDateTime startTime,
            @Param("endTime") OffsetDateTime endTime
    );
}
