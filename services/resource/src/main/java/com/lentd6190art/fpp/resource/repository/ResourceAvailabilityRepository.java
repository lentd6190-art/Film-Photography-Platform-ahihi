
package com.lentd6190art.fpp.resource.repository;

import com.lentd6190art.fpp.resource.model.ResourceAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface ResourceAvailabilityRepository
        extends JpaRepository<ResourceAvailability, UUID> {

    List<ResourceAvailability> findAllByCreativeSpaceIdOrderByStartTimeAsc(
            UUID creativeSpaceId
    );

    List<ResourceAvailability> findAllByEquipmentIdOrderByStartTimeAsc(
            UUID equipmentId
    );

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
            FROM ResourceAvailability a
            WHERE a.creativeSpaceId = :creativeSpaceId
              AND a.status = :status
              AND a.startTime < :endTime
              AND a.endTime > :startTime
            """)
    boolean existsOverlappingCreativeSpaceAvailability(
            @Param("creativeSpaceId") UUID creativeSpaceId,
            @Param("status") String status,
            @Param("startTime") OffsetDateTime startTime,
            @Param("endTime") OffsetDateTime endTime
    );

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
            FROM ResourceAvailability a
            WHERE a.equipmentId = :equipmentId
              AND a.status = :status
              AND a.startTime < :endTime
              AND a.endTime > :startTime
            """)
    boolean existsOverlappingEquipmentAvailability(
            @Param("equipmentId") UUID equipmentId,
            @Param("status") String status,
            @Param("startTime") OffsetDateTime startTime,
            @Param("endTime") OffsetDateTime endTime
    );

    @Query("""
            SELECT a
            FROM ResourceAvailability a
            WHERE a.creativeSpaceId = :creativeSpaceId
              AND a.startTime < :endTime
              AND a.endTime > :startTime
            ORDER BY a.startTime ASC
            """)
    List<ResourceAvailability> findOverlappingCreativeSpaceAvailability(
            @Param("creativeSpaceId") UUID creativeSpaceId,
            @Param("startTime") OffsetDateTime startTime,
            @Param("endTime") OffsetDateTime endTime
    );

    @Query("""
            SELECT a
            FROM ResourceAvailability a
            WHERE a.equipmentId = :equipmentId
              AND a.startTime < :endTime
              AND a.endTime > :startTime
            ORDER BY a.startTime ASC
            """)
    List<ResourceAvailability> findOverlappingEquipmentAvailability(
            @Param("equipmentId") UUID equipmentId,
            @Param("startTime") OffsetDateTime startTime,
            @Param("endTime") OffsetDateTime endTime
    );
}
