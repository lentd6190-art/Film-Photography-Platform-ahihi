package com.lentd6190art.fpp.resource.service;

import com.lentd6190art.fpp.resource.dto.response.BookingCatalogResponse;
import com.lentd6190art.fpp.resource.dto.response.BookingPackageResourceResponse;
import com.lentd6190art.fpp.resource.dto.response.BookingServicePackageResponse;
import com.lentd6190art.fpp.resource.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.resource.exception.ResourceUnavailableException;
import com.lentd6190art.fpp.resource.model.Consumable;
import com.lentd6190art.fpp.resource.model.CreativeSpace;
import com.lentd6190art.fpp.resource.model.Equipment;
import com.lentd6190art.fpp.resource.model.PackageResource;
import com.lentd6190art.fpp.resource.model.ServicePackage;
import com.lentd6190art.fpp.resource.model.enums.AvailabilityStatus;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.repository.ConsumableRepository;
import com.lentd6190art.fpp.resource.repository.CreativeSpaceRepository;
import com.lentd6190art.fpp.resource.repository.EquipmentRepository;
import com.lentd6190art.fpp.resource.repository.PackageResourceRepository;
import com.lentd6190art.fpp.resource.repository.ServicePackageRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class BookingCatalogService {

    private final CreativeSpaceRepository creativeSpaceRepository;
    private final EquipmentRepository equipmentRepository;
    private final ConsumableRepository consumableRepository;
    private final ResourceAvailabilityService resourceAvailabilityService;
    private final ServicePackageRepository servicePackageRepository;
    private final PackageResourceRepository packageResourceRepository;

    public BookingCatalogService(
            CreativeSpaceRepository creativeSpaceRepository,
            EquipmentRepository equipmentRepository,
            ConsumableRepository consumableRepository,
            ResourceAvailabilityService resourceAvailabilityService,
            ServicePackageRepository servicePackageRepository,
            PackageResourceRepository packageResourceRepository) {

        this.creativeSpaceRepository = creativeSpaceRepository;
        this.equipmentRepository = equipmentRepository;
        this.consumableRepository = consumableRepository;
        this.resourceAvailabilityService = resourceAvailabilityService;
        this.servicePackageRepository = servicePackageRepository;
        this.packageResourceRepository = packageResourceRepository;
    }

    public BookingCatalogResponse getBookableResource(
            ResourceType resourceType,
            UUID resourceId) {

        if (resourceType == null || resourceId == null) {
            throw new IllegalArgumentException(
                    "Resource type and resource ID are required");
        }

        return switch (resourceType) {
            case CREATIVE_SPACE -> getBookableCreativeSpace(resourceId);
            case EQUIPMENT -> getBookableEquipment(resourceId);
            case CONSUMABLE -> getBookableConsumable(resourceId);
        };
    }

    public BookingServicePackageResponse getBookableServicePackage(UUID packageId) {
        if (packageId == null) {
            throw new IllegalArgumentException("Package ID is required");
        }

        ServicePackage servicePackage = servicePackageRepository.findById(packageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Service package not found: " + packageId));

        if (!"ACTIVE".equalsIgnoreCase(servicePackage.getStatus())) {
            throw new ResourceUnavailableException(
                    "Service package is not available for booking");
        }

        List<PackageResource> packageResources =
                packageResourceRepository
                        .findAllByServicePackage_IdOrderByCreatedAtAsc(packageId);

        List<BookingPackageResourceResponse> resources = packageResources.stream()
                .map(resource -> validateAndMapPackageResource(
                        resource,
                        servicePackage.getProviderId()))
                .toList();

        return new BookingServicePackageResponse(
                servicePackage.getId(),
                servicePackage.getName(),
                servicePackage.getBasePrice(),
                servicePackage.getDurationMinutes(),
                resources);
    }

    private BookingPackageResourceResponse validateAndMapPackageResource(
            PackageResource packageResource,
            UUID providerId) {

        if (packageResource.getResourceType() == null
                || packageResource.getResourceId() == null
                || packageResource.getQuantity() == null
                || packageResource.getQuantity() <= 0) {
            throw new ResourceUnavailableException(
                    "Service package contains an invalid resource configuration");
        }

        UUID resourceId = packageResource.getResourceId();
        Integer quantity = packageResource.getQuantity();
        boolean required = Boolean.TRUE.equals(packageResource.getRequired());

        switch (packageResource.getResourceType()) {
            case CREATIVE_SPACE -> {
                CreativeSpace space = creativeSpaceRepository
                        .findByIdAndProviderId(resourceId, providerId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Package creative space not found: " + resourceId));

                if (required && (!"ACTIVE".equalsIgnoreCase(space.getStatus())
                        || space.getAvailabilityStatus() != AvailabilityStatus.AVAILABLE)) {
                    throw new ResourceUnavailableException(
                            "Package creative space is not available: " + resourceId);
                }

                if (quantity != 1) {
                    throw new ResourceUnavailableException(
                            "Creative space package quantity must be 1");
                }
            }

            case EQUIPMENT -> {
                Equipment equipment = equipmentRepository
                        .findByIdAndProviderId(resourceId, providerId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Package equipment not found: " + resourceId));

                if (required && !"AVAILABLE".equalsIgnoreCase(equipment.getStatus())) {
                    throw new ResourceUnavailableException(
                            "Package equipment is not available: " + resourceId);
                }

                if (required && (equipment.getTotalQuantity() == null
                        || quantity > equipment.getTotalQuantity())) {
                    throw new ResourceUnavailableException(
                            "Package equipment quantity exceeds available inventory: "
                                    + resourceId);
                }
            }

            case CONSUMABLE -> {
                Consumable consumable = consumableRepository
                        .findByIdAndProviderId(resourceId, providerId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Package consumable not found: " + resourceId));

                if (required && !"ACTIVE".equalsIgnoreCase(consumable.getStatus())) {
                    throw new ResourceUnavailableException(
                            "Package consumable is not active: " + resourceId);
                }

                if (required && (consumable.getStockQuantity() == null
                        || quantity > consumable.getStockQuantity())) {
                    throw new ResourceUnavailableException(
                            "Package consumable quantity exceeds stock: " + resourceId);
                }
            }
        }

        return new BookingPackageResourceResponse(
                resourceId,
                packageResource.getResourceType(),
                quantity,
                packageResource.getRequired());
    }

    private BookingCatalogResponse getBookableCreativeSpace(UUID resourceId) {
        CreativeSpace space = creativeSpaceRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Creative space not found: " + resourceId));

        if (!"ACTIVE".equalsIgnoreCase(space.getStatus())
                || space.getAvailabilityStatus() != AvailabilityStatus.AVAILABLE) {
            throw new ResourceUnavailableException(
                    "Creative space is not available for booking");
        }

        return new BookingCatalogResponse(
                space.getId(),
                ResourceType.CREATIVE_SPACE,
                space.getName(),
                space.getDescription(),
                space.getHourlyPrice(),
                BookingCatalogResponse.PricingUnit.HOUR,
                1,
                null);
    }

    private BookingCatalogResponse getBookableEquipment(UUID resourceId) {
        Equipment equipment = equipmentRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Equipment not found: " + resourceId));

        if (!"AVAILABLE".equalsIgnoreCase(equipment.getStatus())) {
            throw new ResourceUnavailableException(
                    "Equipment is not available for booking");
        }

        return new BookingCatalogResponse(
                equipment.getId(),
                ResourceType.EQUIPMENT,
                equipment.getName(),
                equipment.getDescription(),
                equipment.getRentalPrice(),
                BookingCatalogResponse.PricingUnit.BOOKING,
                equipment.getTotalQuantity(),
                null);
    }

    private BookingCatalogResponse getBookableConsumable(UUID resourceId) {
        Consumable consumable = consumableRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Consumable not found: " + resourceId));

        if (!"ACTIVE".equalsIgnoreCase(consumable.getStatus())
                || consumable.getStockQuantity() == null
                || consumable.getStockQuantity() <= 0) {
            throw new ResourceUnavailableException(
                    "Consumable is not available for booking");
        }

        return new BookingCatalogResponse(
                consumable.getId(),
                ResourceType.CONSUMABLE,
                consumable.getName(),
                consumable.getDescription(),
                consumable.getUnitPrice(),
                BookingCatalogResponse.PricingUnit.UNIT,
                consumable.getStockQuantity(),
                consumable.getUnit());
    }

    public boolean checkAvailability(
            ResourceType resourceType,
            UUID resourceId,
            OffsetDateTime startTime,
            OffsetDateTime endTime) {

        return resourceAvailabilityService.isAvailableForBooking(
                resourceType,
                resourceId,
                startTime,
                endTime);
    }
}
