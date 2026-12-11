package com.lentd6190art.fpp.booking.reservation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ServiceSessionCheckoutRequest(

                @Size(max = 2000, message = "Notes must not exceed 2000 characters") String notes,

                @Valid @Size(max = 20, message = "Cannot add more than 20 additional services") List<@Valid SessionAdditionalServiceRequest> additionalServices

) {
}
