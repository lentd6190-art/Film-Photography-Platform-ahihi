package com.lentd6190art.fpp.resource.dto.request;

import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ResourceOwnershipItemRequest(

                @NotNull ResourceType resourceType,

                @NotNull UUID resourceId) {
}
