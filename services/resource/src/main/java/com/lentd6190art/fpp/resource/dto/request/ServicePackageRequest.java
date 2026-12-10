package com.lentd6190art.fpp.resource.dto.request;

import com.lentd6190art.fpp.resource.model.enums.PackageType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;

public record ServicePackageRequest(
        @NotBlank String name,
        String description,
        @NotNull PackageType packageType,
        @NotNull @DecimalMin("0.0") BigDecimal basePrice,
        @NotNull @Positive Integer durationMinutes,
        @NotNull @Min(0) Integer capacity,
        String status,
        List<String> supportingServices,
        List<String> images,
        String termsAndPolicies,
        List<@Valid PackageResourceRequest> resources
) {
}
