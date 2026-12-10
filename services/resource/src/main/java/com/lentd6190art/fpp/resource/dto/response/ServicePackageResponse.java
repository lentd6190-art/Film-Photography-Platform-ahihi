package com.lentd6190art.fpp.resource.dto.response;

import com.lentd6190art.fpp.resource.model.enums.PackageType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ServicePackageResponse(
        UUID id,
        UUID providerId,
        String name,
        String description,
        PackageType packageType,
        BigDecimal basePrice,
        Integer durationMinutes,
        Integer capacity,
        String status,
        List<String> supportingServices,
        List<String> images,
        String termsAndPolicies,
        List<PackageResourceResponse> resources,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
