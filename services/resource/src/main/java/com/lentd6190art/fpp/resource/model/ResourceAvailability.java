
package com.lentd6190art.fpp.resource.model;

import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "resource_availability",
    indexes = {
        @Index(
            name = "idx_resource_availability_space_time",
            columnList = "creative_space_id, start_time, end_time"
        ),
        @Index(
            name = "idx_resource_availability_equipment_time",
            columnList = "equipment_id, start_time, end_time"
        )
    }
)
public class ResourceAvailability {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "creative_space_id")
    private UUID creativeSpaceId;

    @Column(name = "equipment_id")
    private UUID equipmentId;

    @Column(name = "start_time", nullable = false)
    private OffsetDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private OffsetDateTime endTime;

    @Column(nullable = false, length = 30)
    private String status = "AVAILABLE";

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = OffsetDateTime.now();
    }

    public ResourceAvailability() {
    }

    public UUID getId() {
        return id;
    }

    public UUID getCreativeSpaceId() {
        return creativeSpaceId;
    }

    public void setCreativeSpaceId(UUID creativeSpaceId) {
        this.creativeSpaceId = creativeSpaceId;
    }

    public UUID getEquipmentId() {
        return equipmentId;
    }

    public void setEquipmentId(UUID equipmentId) {
        this.equipmentId = equipmentId;
    }

    public OffsetDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(OffsetDateTime startTime) {
        this.startTime = startTime;
    }

    public OffsetDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(OffsetDateTime endTime) {
        this.endTime = endTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
