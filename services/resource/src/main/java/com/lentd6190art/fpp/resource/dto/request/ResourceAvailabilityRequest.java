
package com.lentd6190art.fpp.resource.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record ResourceAvailabilityRequest(

        @NotNull
        OffsetDateTime startTime,

        @NotNull
        OffsetDateTime endTime,

        @NotBlank
        @Pattern(regexp = "AVAILABLE|BLOCKED",
                message = "Status must be AVAILABLE or BLOCKED")
        String status,

        @Size(max = 2000)
        String notes
) {
}
