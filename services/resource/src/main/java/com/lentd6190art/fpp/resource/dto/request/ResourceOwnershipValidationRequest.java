package com.lentd6190art.fpp.resource.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ResourceOwnershipValidationRequest(

                @NotEmpty @Size(max = 50) List<@NotNull @Valid ResourceOwnershipItemRequest> resources) {
}
