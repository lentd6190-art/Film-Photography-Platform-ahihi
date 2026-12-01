
package com.lentd6190art.fpp.resource.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MaintenanceRecordRequest(

        @NotBlank
        @Size(max = 100)
        String maintenanceType,

        String description,

        @NotNull
        OffsetDateTime scheduledAt,

        OffsetDateTime scheduledEndAt,

        @NotBlank
        String reason,

        @NotNull
        @Digits(integer = 10, fraction = 2)
        @DecimalMin(value = "0.00")
        BigDecimal cost
) {
}
