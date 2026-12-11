package com.lentd6190art.fpp.resource.service;

import com.lentd6190art.fpp.resource.config.ProviderAuthenticationDetails;
import com.lentd6190art.fpp.resource.dto.request.ResourceOwnershipItemRequest;
import com.lentd6190art.fpp.resource.dto.request.ResourceOwnershipValidationRequest;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.repository.ConsumableRepository;
import com.lentd6190art.fpp.resource.repository.CreativeSpaceRepository;
import com.lentd6190art.fpp.resource.repository.EquipmentRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ResourceOwnershipService {

    private final CreativeSpaceRepository creativeSpaceRepository;
    private final EquipmentRepository equipmentRepository;
    private final ConsumableRepository consumableRepository;

    public ResourceOwnershipService(
            CreativeSpaceRepository creativeSpaceRepository,
            EquipmentRepository equipmentRepository,
            ConsumableRepository consumableRepository) {
        this.creativeSpaceRepository = creativeSpaceRepository;
        this.equipmentRepository = equipmentRepository;
        this.consumableRepository = consumableRepository;
    }

    public void validateOwnership(
            ResourceOwnershipValidationRequest request,
            Authentication authentication) {

        UUID providerId = getProviderId(authentication);

        for (ResourceOwnershipItemRequest resource : request.resources()) {
            if (!isOwnedByProvider(resource.resourceType(), resource.resourceId(), providerId)) {
                throw new AccessDeniedException(
                        "One or more resources are not owned by the authenticated provider");
            }
        }
    }

    private UUID getProviderId(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getDetails() instanceof ProviderAuthenticationDetails details)
                || details.providerId() == null) {
            throw new AccessDeniedException(
                    "A valid service provider identity is required");
        }

        return details.providerId();
    }

    private boolean isOwnedByProvider(
            ResourceType resourceType,
            UUID resourceId,
            UUID providerId) {

        if (resourceType == null || resourceId == null) {
            throw new IllegalArgumentException(
                    "Resource type and resource ID are required");
        }

        return switch (resourceType) {
            case CREATIVE_SPACE ->
                    creativeSpaceRepository.findByIdAndProviderId(resourceId, providerId).isPresent();

            case EQUIPMENT ->
                    equipmentRepository.findByIdAndProviderId(resourceId, providerId).isPresent();

            case CONSUMABLE ->
                    consumableRepository.findByIdAndProviderId(resourceId, providerId).isPresent();
        };
    }
}
