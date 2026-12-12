
package com.lentd6190art.fpp.booking.reservation.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Resource information returned by the Resource Service
 * for reservation processing.
 */
public record BookingCatalogResponse(

        UUID id,

        String resourceType,

        String name,

        String description,

        BigDecimal unitPrice,

        String pricingUnit,

        Integer availableQuantity,

        String unit

) {
}
