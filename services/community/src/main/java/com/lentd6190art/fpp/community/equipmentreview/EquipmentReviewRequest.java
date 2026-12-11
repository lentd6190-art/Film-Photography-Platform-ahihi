package com.lentd6190art.fpp.community.equipmentreview;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record EquipmentReviewRequest(

        @NotNull
        UUID resourceId,

        @NotNull
        @Min(1)
        @Max(5)
        Short rating,

        @Size(max = 5000)
        String comment
) {
}