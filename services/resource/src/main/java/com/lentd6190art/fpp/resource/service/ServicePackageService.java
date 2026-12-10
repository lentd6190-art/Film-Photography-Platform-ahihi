package com.lentd6190art.fpp.resource.service;

import com.lentd6190art.fpp.resource.config.ProviderAuthenticationDetails;
import com.lentd6190art.fpp.resource.dto.request.PackageResourceRequest;
import com.lentd6190art.fpp.resource.dto.request.ServicePackageRequest;
import com.lentd6190art.fpp.resource.dto.response.PackageResourceResponse;
import com.lentd6190art.fpp.resource.dto.response.PageResponse;
import com.lentd6190art.fpp.resource.dto.response.PaginationMetadata;
import com.lentd6190art.fpp.resource.dto.response.ServicePackageResponse;
import com.lentd6190art.fpp.resource.exception.ResourceNotFoundException;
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

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ServicePackageService {

    private final ServicePackageRepository servicePackageRepository;
    private final PackageResourceRepository packageResourceRepository;
    private final CreativeSpaceRepository creativeSpaceRepository;
    private final EquipmentRepository equipmentRepository;
    private final ConsumableRepository consumableRepository;

    public ServicePackageService(
            ServicePackageRepository servicePackageRepository,
            PackageResourceRepository packageResourceRepository,
            CreativeSpaceRepository creativeSpaceRepository,
            EquipmentRepository equipmentRepository,
            ConsumableRepository consumableRepository) {
        this.servicePackageRepository = servicePackageRepository;
        this.packageResourceRepository = packageResourceRepository;
        this.creativeSpaceRepository = creativeSpaceRepository;
        this.equipmentRepository = equipmentRepository;
        this.consumableRepository = consumableRepository;
    }

    @Transactional
    public ServicePackageResponse createPackage(
            ServicePackageRequest request,
            Authentication authentication) {

        UUID providerId = getProviderId(authentication);
        validateRequest(request);
        validatePackageResources(request.resources(), providerId);

        ServicePackage entity = new ServicePackage();
        entity.setProviderId(providerId);
        applyRequest(entity, request);

        ServicePackage saved = servicePackageRepository.save(entity);
        replaceResources(saved, request.resources());

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ServicePackageResponse> getPackages(
            int page,
            int size,
            Authentication authentication) {

        validatePagination(page, size);
        UUID providerId = getProviderId(authentication);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
        Page<ServicePackageResponse> result = servicePackageRepository
                .findAllByProviderId(providerId, pageable)
                .map(this::toResponse);

        PaginationMetadata metadata = new PaginationMetadata(
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.hasNext(),
                result.hasPrevious());

        return new PageResponse<>(result.getContent(), metadata);
    }

    @Transactional(readOnly = true)
    public ServicePackageResponse getPackage(
            UUID id,
            Authentication authentication) {

        UUID providerId = getProviderId(authentication);
        return toResponse(findOwnedPackage(id, providerId));
    }

    @Transactional
    public ServicePackageResponse updatePackage(
            UUID id,
            ServicePackageRequest request,
            Authentication authentication) {

        UUID providerId = getProviderId(authentication);
        validateRequest(request);

        ServicePackage entity = findOwnedPackage(id, providerId);
        validatePackageResources(request.resources(), providerId);

        applyRequest(entity, request);
        ServicePackage saved = servicePackageRepository.save(entity);

        replaceResources(saved, request.resources());

        return toResponse(saved);
    }

    @Transactional
    public void deactivatePackage(
            UUID id,
            Authentication authentication) {

        UUID providerId = getProviderId(authentication);
        ServicePackage entity = findOwnedPackage(id, providerId);

        entity.setStatus("INACTIVE");
        servicePackageRepository.save(entity);
    }

    private void validateRequest(ServicePackageRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request must not be null");
        }

        if (request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("Package name is required");
        }

        if (request.name().length() > 200) {
            throw new IllegalArgumentException(
                    "Package name must not exceed 200 characters");
        }

        if (request.packageType() == null) {
            throw new IllegalArgumentException("Package type is required");
        }

        if (request.basePrice() == null
                || request.basePrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Package base price must not be negative");
        }

        if (request.durationMinutes() == null || request.durationMinutes() <= 0) {
            throw new IllegalArgumentException(
                    "Package duration must be greater than zero");
        }

        if (request.capacity() == null || request.capacity() < 0) {
            throw new IllegalArgumentException(
                    "Package capacity must not be negative");
        }

        if (request.status() != null
                && !Set.of("ACTIVE", "INACTIVE").contains(request.status())) {
            throw new IllegalArgumentException("Invalid package status");
        }

        if (request.resources() != null) {
            Set<String> identities = new HashSet<>();

            for (PackageResourceRequest resource : request.resources()) {
                if (resource == null
                        || resource.resourceType() == null
                        || resource.resourceId() == null) {
                    throw new IllegalArgumentException(
                            "Resource type and ID are required");
                }

                if (resource.quantity() == null || resource.quantity() <= 0) {
                    throw new IllegalArgumentException(
                            "Resource quantity must be greater than zero");
                }

                String identity = resource.resourceType() + ":" + resource.resourceId();
                if (!identities.add(identity)) {
                    throw new IllegalArgumentException(
                            "Duplicate resource in package: " + identity);
                }
            }
        }

        validateStringList(request.supportingServices(), "Supporting service");
        validateStringList(request.images(), "Package image");
    }

    private void validateStringList(List<String> values, String fieldName) {
        if (values == null) {
            return;
        }

        if (values.stream().anyMatch(value -> value == null || value.isBlank())) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
    }

    private void validatePackageResources(
            List<PackageResourceRequest> resources,
            UUID providerId) {

        if (resources == null) {
            return;
        }

        for (PackageResourceRequest resource : resources) {
            switch (resource.resourceType()) {
                case CREATIVE_SPACE -> {
                    CreativeSpace entity = creativeSpaceRepository
                            .findByIdAndProviderId(resource.resourceId(), providerId)
                            .orElseThrow(() -> new ResourceNotFoundException(
                                    "Creative space not found: " + resource.resourceId()));

                    if (entity.getAvailabilityStatus() != AvailabilityStatus.AVAILABLE
                            || !"ACTIVE".equals(entity.getStatus())) {
                        throw new IllegalArgumentException(
                                "Creative space is not available: " + resource.resourceId());
                    }
                }

                case EQUIPMENT -> {
                    Equipment entity = equipmentRepository
                            .findByIdAndProviderId(resource.resourceId(), providerId)
                            .orElseThrow(() -> new ResourceNotFoundException(
                                    "Equipment not found: " + resource.resourceId()));

                    if (!"AVAILABLE".equals(entity.getStatus())) {
                        throw new IllegalArgumentException(
                                "Equipment is not available: " + resource.resourceId());
                    }

                    if (resource.quantity() > entity.getTotalQuantity()) {
                        throw new IllegalArgumentException(
                                "Requested equipment quantity exceeds total quantity: "
                                        + resource.resourceId());
                    }
                }

                case CONSUMABLE -> {
                    Consumable entity = consumableRepository
                            .findByIdAndProviderId(resource.resourceId(), providerId)
                            .orElseThrow(() -> new ResourceNotFoundException(
                                    "Consumable not found: " + resource.resourceId()));

                    if (!"ACTIVE".equals(entity.getStatus())) {
                        throw new IllegalArgumentException(
                                "Consumable is not active: " + resource.resourceId());
                    }

                    if (resource.quantity() > entity.getStockQuantity()) {
                        throw new IllegalArgumentException(
                                "Requested consumable quantity exceeds stock: "
                                        + resource.resourceId());
                    }
                }
            }
        }
    }

    private void applyRequest(
            ServicePackage entity,
            ServicePackageRequest request) {

        entity.setName(request.name().trim());
        entity.setDescription(request.description());
        entity.setPackageType(request.packageType());
        entity.setBasePrice(request.basePrice());
        entity.setDurationMinutes(request.durationMinutes());
        entity.setCapacity(request.capacity());

        if (request.status() != null) {
            entity.setStatus(request.status());
        }

        entity.setSupportingServices(request.supportingServices());
        entity.setImages(request.images());
        entity.setTermsAndPolicies(request.termsAndPolicies());
    }

    private void replaceResources(
            ServicePackage servicePackage,
            List<PackageResourceRequest> resources) {

        packageResourceRepository.deleteAllByServicePackage_Id(
                servicePackage.getId());

        if (resources == null || resources.isEmpty()) {
            return;
        }

        List<PackageResource> entities = new ArrayList<>();

        for (PackageResourceRequest request : resources) {
            PackageResource entity = new PackageResource();
            entity.setServicePackage(servicePackage);
            entity.setResourceType(request.resourceType());
            entity.setResourceId(request.resourceId());
            entity.setQuantity(request.quantity());
            entity.setRequired(
                    request.required() == null || request.required());

            entities.add(entity);
        }

        packageResourceRepository.saveAll(entities);
    }

    private ServicePackageResponse toResponse(ServicePackage entity) {
        List<PackageResourceResponse> resources = packageResourceRepository
                .findAllByServicePackage_IdOrderByCreatedAtAsc(entity.getId())
                .stream()
                .map(resource -> new PackageResourceResponse(
                        resource.getId(),
                        resource.getResourceType(),
                        resource.getResourceId(),
                        resource.getQuantity(),
                        resource.getRequired()))
                .toList();

        return new ServicePackageResponse(
                entity.getId(),
                entity.getProviderId(),
                entity.getName(),
                entity.getDescription(),
                entity.getPackageType(),
                entity.getBasePrice(),
                entity.getDurationMinutes(),
                entity.getCapacity(),
                entity.getStatus(),
                entity.getSupportingServices(),
                entity.getImages(),
                entity.getTermsAndPolicies(),
                resources,
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    private ServicePackage findOwnedPackage(UUID id, UUID providerId) {
        if (id == null) {
            throw new IllegalArgumentException("Package ID is required");
        }

        return servicePackageRepository.findByIdAndProviderId(id, providerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Service package not found: " + id));
    }

    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("Page index must not be negative");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100");
        }
    }

    private UUID getProviderId(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException(
                    "Authenticated provider access is required");
        }

        if (!(authentication.getDetails()
                instanceof ProviderAuthenticationDetails details)
                || details.providerId() == null) {
            throw new AccessDeniedException(
                    "Approved provider identity is required");
        }

        return details.providerId();
    }
}
