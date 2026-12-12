package com.lentd6190art.fpp.community.equipmentreview;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EquipmentReviewStatusRequest(
        @NotNull EquipmentReviewStatus status,
        @Size(max = 1000) String reason
) {}