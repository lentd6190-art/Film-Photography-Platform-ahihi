package com.lentd6190art.fpp.booking.reservation.dto;

import com.lentd6190art.fpp.booking.reservation.ResourceType;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ResourceOwnershipItemRequest(
        @NotNull ResourceType resourceType,
        @NotNull UUID resourceId) {
}