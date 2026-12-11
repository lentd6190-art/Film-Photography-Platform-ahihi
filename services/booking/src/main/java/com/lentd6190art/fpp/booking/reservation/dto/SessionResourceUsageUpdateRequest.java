package com.lentd6190art.fpp.booking.reservation.dto;

import jakarta.validation.constraints.Size;

public record SessionResourceUsageUpdateRequest(

        @Size(max = 2000, message = "Usage notes must not exceed 2000 characters")
        String usageNotes

) {
}
