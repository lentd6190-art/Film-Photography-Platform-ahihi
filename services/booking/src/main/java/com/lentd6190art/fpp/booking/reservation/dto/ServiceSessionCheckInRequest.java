package com.lentd6190art.fpp.booking.reservation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ServiceSessionCheckInRequest(

                @NotBlank(message = "Booking reference is required") @Pattern(regexp = "^[A-Fa-f0-9]{32}$", message = "Booking reference must contain exactly 32 hexadecimal characters") String bookingReference

) {
}
