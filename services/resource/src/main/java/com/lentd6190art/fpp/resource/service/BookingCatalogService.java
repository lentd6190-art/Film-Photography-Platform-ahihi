package com.lentd6190art.fpp.resource.service;

import com.lentd6190art.fpp.resource.dto.response.BookingCatalogResponse;
import com.lentd6190art.fpp.resource.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.resource.exception.ResourceUnavailableException;
import com.lentd6190art.fpp.resource.model.Consumable;
import com.lentd6190art.fpp.resource.model.CreativeSpace;
import com.lentd6190art.fpp.resource.model.Equipment;
import com.lentd6190art.fpp.resource.model.enums.AvailabilityStatus;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.repository.ConsumableRepository;
import com.lentd6190art.fpp.resource.repository.CreativeSpaceRepository;
import com.lentd6190art.fpp.resource.repository.EquipmentRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.time.OffsetDateTime;

@Service
public class BookingCatalogService {

        private final CreativeSpaceRepository creativeSpaceRepository;
        private final EquipmentRepository equipmentRepository;
        private final ConsumableRepository consumableRepository;
        private final ResourceAvailabilityService resourceAvailabilityService;

        public BookingCatalogService(
                CreativeSpaceRepository creativeSpaceRepository,
                EquipmentRepository equipmentRepository,
                ConsumableRepository consumableRepository,
                ResourceAvailabilityService resourceAvailabilityService)
        {
                this.creativeSpaceRepository = creativeSpaceRepository;
                this.equipmentRepository = equipmentRepository;
                this.consumableRepository = consumableRepository;
                this.resourceAvailabilityService = resourceAvailabilityService;
        }

        /**
         * Retrieves a resource that is eligible for booking.
         *
         * This method checks basic resource status only.
         * Time-slot availability, maintenance periods and booking conflicts
         * are handled by subsequent booking validation workflows.
         */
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
                OffsetDateTime endTime)
        {
        return resourceAvailabilityService.isAvailableForBooking(
                resourceType,
                resourceId,
                startTime,
                endTime);
        }
}