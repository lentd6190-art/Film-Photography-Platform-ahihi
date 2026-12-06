package com.lentd6190art.fpp.resource.dto.response;

import com.lentd6190art.fpp.resource.model.enums.ResourceType;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Public resource information required by the Booking Service.
 *
 * This response deliberately excludes provider-specific information.
 */
public record BookingCatalogResponse(
        UUID id,
        ResourceType resourceType,
        String name,
        String description,
        BigDecimal unitPrice,
        PricingUnit pricingUnit,
        Integer availableQuantity,
        String unit
) {

    public enum PricingUnit {
        HOUR,
        BOOKING,
        UNIT
    }
}