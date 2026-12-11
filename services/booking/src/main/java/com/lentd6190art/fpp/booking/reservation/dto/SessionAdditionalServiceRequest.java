package com.lentd6190art.fpp.booking.reservation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SessionAdditionalServiceRequest(

                @NotBlank(message = "Service name is required") @Size(max = 200, message = "Service name must not exceed 200 characters") String serviceName,

                @NotNull(message = "Quantity is required") @Positive(message = "Quantity must be greater than zero") Integer quantity,

                @NotNull(message = "Unit price is required") @DecimalMin(value = "0.00", message = "Unit price cannot be negative") @Digits(integer = 10, fraction = 2, message = "Unit price must have at most 10 integer digits and 2 decimal places") BigDecimal unitPrice,

                @Size(max = 2000, message = "Notes must not exceed 2000 characters") String notes

) {
}
