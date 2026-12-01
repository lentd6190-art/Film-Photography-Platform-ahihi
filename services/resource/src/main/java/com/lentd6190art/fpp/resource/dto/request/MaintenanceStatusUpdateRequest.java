
package com.lentd6190art.fpp.resource.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record MaintenanceStatusUpdateRequest(

        @NotBlank
        @Pattern(
                regexp = "SCHEDULED|IN_PROGRESS|COMPLETED|CANCELLED",
                message = "Status must be SCHEDULED, IN_PROGRESS, COMPLETED or CANCELLED"
        )
        String status
) {
}
