package com.lentd6190art.fpp.community.workshop;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class WorkshopRegistrationId implements Serializable {

    private UUID workshopId;
    private UUID userId;

    public WorkshopRegistrationId() {
    }

    public WorkshopRegistrationId(UUID workshopId, UUID userId) {
        this.workshopId = workshopId;
        this.userId = userId;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object)
            return true;
        if (!(object instanceof WorkshopRegistrationId that))
            return false;
        return Objects.equals(workshopId, that.workshopId)
                && Objects.equals(userId, that.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(workshopId, userId);
    }
}