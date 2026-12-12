package com.lentd6190art.fpp.resource.service;

import com.lentd6190art.fpp.resource.dto.response.BookingCatalogResponse;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BookingCatalogServiceTest {
        private BookingCatalogService bookingCatalogService;
        private CreativeSpaceRepository creativeSpaceRepository;
        private EquipmentRepository equipmentRepository;
        private ConsumableRepository consumableRepository;
        private ResourceAvailabilityService resourceAvailabilityService;
        private ServicePackageRepository servicePackageRepository;
        private PackageResourceRepository packageResourceRepository;

        @BeforeEach
        void setUp() {
                creativeSpaceRepository = mock(CreativeSpaceRepository.class);
                equipmentRepository = mock(EquipmentRepository.class);
                consumableRepository = mock(ConsumableRepository.class);
                resourceAvailabilityService = mock(ResourceAvailabilityService.class);
                servicePackageRepository = mock(ServicePackageRepository.class);
                packageResourceRepository = mock(PackageResourceRepository.class);

                bookingCatalogService = new BookingCatalogService(
                                creativeSpaceRepository,
                                equipmentRepository,
                                consumableRepository,
                                resourceAvailabilityService,
                                servicePackageRepository,
                                packageResourceRepository
                );
        }

        // Creative Space

        @Test
        void getBookableResource_shouldReturnCreativeSpace_whenAvailable() {
                UUID resourceId = UUID.randomUUID();

                CreativeSpace space = createCreativeSpace(
                                resourceId,
                                "ACTIVE",
                                AvailabilityStatus.AVAILABLE);

                when(creativeSpaceRepository.findById(resourceId))
                                .thenReturn(Optional.of(space));

                BookingCatalogResponse response = bookingCatalogService.getBookableResource(
                                ResourceType.CREATIVE_SPACE,
                                resourceId);

                assertNotNull(response);
                assertEquals(resourceId, response.id());
                assertEquals(ResourceType.CREATIVE_SPACE, response.resourceType());
                assertEquals("FPP Studio", response.name());
                assertEquals("Photography studio", response.description());
                assertEquals(new BigDecimal("250000.00"), response.unitPrice());
                assertEquals(
                                BookingCatalogResponse.PricingUnit.HOUR,
                                response.pricingUnit());
                assertEquals(1, response.availableQuantity());
                assertEquals(null, response.unit());

                verify(creativeSpaceRepository).findById(resourceId);
                verifyNoInteractions(equipmentRepository, consumableRepository);
        }

        @Test
        void getBookableResource_shouldRejectInactiveCreativeSpace() {
                UUID resourceId = UUID.randomUUID();

                CreativeSpace space = createCreativeSpace(
                                resourceId,
                                "INACTIVE",
                                AvailabilityStatus.AVAILABLE);

                when(creativeSpaceRepository.findById(resourceId))
                                .thenReturn(Optional.of(space));

                assertThrows(
                                ResourceUnavailableException.class,
                                () -> bookingCatalogService.getBookableResource(
                                                ResourceType.CREATIVE_SPACE,
                                                resourceId));
        }

        @Test
        void getBookableResource_shouldRejectUnavailableCreativeSpace() {
                UUID resourceId = UUID.randomUUID();

                CreativeSpace space = createCreativeSpace(
                                resourceId,
                                "ACTIVE",
                                AvailabilityStatus.MAINTENANCE);

                when(creativeSpaceRepository.findById(resourceId))
                                .thenReturn(Optional.of(space));

                assertThrows(
                                ResourceUnavailableException.class,
                                () -> bookingCatalogService.getBookableResource(
                                                ResourceType.CREATIVE_SPACE,
                                                resourceId));
        }

        // Equipment

        @Test
        void getBookableResource_shouldReturnEquipment_whenAvailable() {
                UUID resourceId = UUID.randomUUID();

                Equipment equipment = createEquipment(resourceId, "AVAILABLE");

                when(equipmentRepository.findById(resourceId))
                                .thenReturn(Optional.of(equipment));

                BookingCatalogResponse response = bookingCatalogService.getBookableResource(
                                ResourceType.EQUIPMENT,
                                resourceId);

                assertNotNull(response);
                assertEquals(resourceId, response.id());
                assertEquals(ResourceType.EQUIPMENT, response.resourceType());
                assertEquals("Canon Camera", response.name());
                assertEquals("Camera equipment", response.description());
                assertEquals(new BigDecimal("500000.00"), response.unitPrice());
                assertEquals(
                                BookingCatalogResponse.PricingUnit.BOOKING,
                                response.pricingUnit());
                assertEquals(1, response.availableQuantity());
                assertEquals(null, response.unit());

                verify(equipmentRepository).findById(resourceId);
                verifyNoInteractions(creativeSpaceRepository, consumableRepository);
        }

        @Test
        void getBookableResource_shouldRejectUnavailableEquipment() {
                UUID resourceId = UUID.randomUUID();

                Equipment equipment = createEquipment(resourceId, "MAINTENANCE");

                when(equipmentRepository.findById(resourceId))
                                .thenReturn(Optional.of(equipment));

                assertThrows(
                                ResourceUnavailableException.class,
                                () -> bookingCatalogService.getBookableResource(
                                                ResourceType.EQUIPMENT,
                                                resourceId));
        }

        // Consumable

        @Test
        void getBookableResource_shouldReturnConsumable_whenActiveAndInStock() {
                UUID resourceId = UUID.randomUUID();

                Consumable consumable = createConsumable(
                                resourceId,
                                "ACTIVE",
                                25);

                when(consumableRepository.findById(resourceId))
                                .thenReturn(Optional.of(consumable));

                BookingCatalogResponse response = bookingCatalogService.getBookableResource(
                                ResourceType.CONSUMABLE,
                                resourceId);

                assertNotNull(response);
                assertEquals(resourceId, response.id());
                assertEquals(ResourceType.CONSUMABLE, response.resourceType());
                assertEquals("Kodak Portra 400", response.name());
                assertEquals("35mm film roll", response.description());
                assertEquals(new BigDecimal("350000.00"), response.unitPrice());
                assertEquals(
                                BookingCatalogResponse.PricingUnit.UNIT,
                                response.pricingUnit());
                assertEquals(25, response.availableQuantity());
                assertEquals("roll", response.unit());

                verify(consumableRepository).findById(resourceId);
                verifyNoInteractions(creativeSpaceRepository, equipmentRepository);
        }

        @Test
        void getBookableResource_shouldRejectInactiveConsumable() {
                UUID resourceId = UUID.randomUUID();

                Consumable consumable = createConsumable(
                                resourceId,
                                "INACTIVE",
                                25);

                when(consumableRepository.findById(resourceId))
                                .thenReturn(Optional.of(consumable));

                assertThrows(
                                ResourceUnavailableException.class,
                                () -> bookingCatalogService.getBookableResource(
                                                ResourceType.CONSUMABLE,
                                                resourceId));
        }

        @Test
        void getBookableResource_shouldRejectConsumableWithZeroStock() {
                UUID resourceId = UUID.randomUUID();

                Consumable consumable = createConsumable(
                                resourceId,
                                "ACTIVE",
                                0);

                when(consumableRepository.findById(resourceId))
                                .thenReturn(Optional.of(consumable));

                assertThrows(
                                ResourceUnavailableException.class,
                                () -> bookingCatalogService.getBookableResource(
                                                ResourceType.CONSUMABLE,
                                                resourceId));
        }

        @Test
        void getBookableResource_shouldRejectConsumableWithNullStock() {
                UUID resourceId = UUID.randomUUID();

                Consumable consumable = createConsumable(
                                resourceId,
                                "ACTIVE",
                                null);

                when(consumableRepository.findById(resourceId))
                                .thenReturn(Optional.of(consumable));

                assertThrows(
                                ResourceUnavailableException.class,
                                () -> bookingCatalogService.getBookableResource(
                                                ResourceType.CONSUMABLE,
                                                resourceId));
        }

        // Resource not found

        @Test
        void getBookableResource_shouldThrowNotFound_whenCreativeSpaceDoesNotExist() {
                UUID resourceId = UUID.randomUUID();

                when(creativeSpaceRepository.findById(resourceId))
                                .thenReturn(Optional.empty());

                assertThrows(
                                ResourceNotFoundException.class,
                                () -> bookingCatalogService.getBookableResource(
                                                ResourceType.CREATIVE_SPACE,
                                                resourceId));
        }

        @Test
        void getBookableResource_shouldThrowNotFound_whenEquipmentDoesNotExist() {
                UUID resourceId = UUID.randomUUID();

                when(equipmentRepository.findById(resourceId))
                                .thenReturn(Optional.empty());

                assertThrows(
                                ResourceNotFoundException.class,
                                () -> bookingCatalogService.getBookableResource(
                                                ResourceType.EQUIPMENT,
                                                resourceId));
        }

        @Test
        void getBookableResource_shouldThrowNotFound_whenConsumableDoesNotExist() {
                UUID resourceId = UUID.randomUUID();

                when(consumableRepository.findById(resourceId))
                                .thenReturn(Optional.empty());

                assertThrows(
                                ResourceNotFoundException.class,
                                () -> bookingCatalogService.getBookableResource(
                                                ResourceType.CONSUMABLE,
                                                resourceId));
        }

        // Input validation

        @Test
        void getBookableResource_shouldRejectNullResourceType() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> bookingCatalogService.getBookableResource(
                                                null,
                                                UUID.randomUUID()));

                verifyNoInteractions(
                                creativeSpaceRepository,
                                equipmentRepository,
                                consumableRepository);
        }

        @Test
        void getBookableResource_shouldRejectNullResourceId() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> bookingCatalogService.getBookableResource(
                                                ResourceType.CREATIVE_SPACE,
                                                null));

                verifyNoInteractions(
                                creativeSpaceRepository,
                                equipmentRepository,
                                consumableRepository);
        }

        // Service Package

        @Test
        void getBookableServicePackage_shouldReturnActivePackageWithValidResources() {
                UUID packageId = UUID.randomUUID();
                UUID providerId = UUID.randomUUID();
                UUID consumableId = UUID.randomUUID();

                ServicePackage servicePackage = new ServicePackage();
                ReflectionTestUtils.setField(servicePackage, "id", packageId);
                servicePackage.setProviderId(providerId);
                servicePackage.setName("Film Developing Package");
                servicePackage.setBasePrice(new BigDecimal("250000"));
                servicePackage.setDurationMinutes(120);
                servicePackage.setStatus("ACTIVE");

                PackageResource packageResource = new PackageResource();
                packageResource.setServicePackage(servicePackage);
                packageResource.setResourceType(ResourceType.CONSUMABLE);
                packageResource.setResourceId(consumableId);
                packageResource.setQuantity(2);
                packageResource.setRequired(true);

                Consumable consumable = createConsumable(
                                consumableId, "ACTIVE", 5);

                when(servicePackageRepository.findById(packageId))
                                .thenReturn(Optional.of(servicePackage));
                when(packageResourceRepository
                                .findAllByServicePackage_IdOrderByCreatedAtAsc(packageId))
                                .thenReturn(java.util.List.of(packageResource));
                when(consumableRepository.findByIdAndProviderId(consumableId, providerId))
                                .thenReturn(Optional.of(consumable));

                var response = bookingCatalogService.getBookableServicePackage(packageId);

                assertEquals(packageId, response.id());
                assertEquals("Film Developing Package", response.name());
                assertEquals(new BigDecimal("250000"), response.basePrice());
                assertEquals(120, response.durationMinutes());
                assertEquals(1, response.resources().size());
                assertEquals(consumableId, response.resources().get(0).resourceId());
                assertEquals(ResourceType.CONSUMABLE, response.resources().get(0).resourceType());
                assertEquals(2, response.resources().get(0).quantity());
                assertEquals(true, response.resources().get(0).required());

                verify(servicePackageRepository).findById(packageId);
                verify(packageResourceRepository)
                                .findAllByServicePackage_IdOrderByCreatedAtAsc(packageId);
                verify(consumableRepository).findByIdAndProviderId(consumableId, providerId);
        }

        @Test
        void getBookableServicePackage_shouldAllowOptionalEquipmentUnderMaintenance() {
                UUID packageId = UUID.randomUUID();
                UUID providerId = UUID.randomUUID();
                UUID equipmentId = UUID.randomUUID();

                ServicePackage servicePackage = new ServicePackage();
                ReflectionTestUtils.setField(servicePackage, "id", packageId);
                servicePackage.setProviderId(providerId);
                servicePackage.setStatus("ACTIVE");

                PackageResource packageResource = new PackageResource();
                packageResource.setServicePackage(servicePackage);
                packageResource.setResourceType(ResourceType.EQUIPMENT);
                packageResource.setResourceId(equipmentId);
                packageResource.setQuantity(1);
                packageResource.setRequired(false);

                Equipment equipment = createEquipment(equipmentId, "MAINTENANCE");

                when(servicePackageRepository.findById(packageId))
                                .thenReturn(Optional.of(servicePackage));
                when(packageResourceRepository
                                .findAllByServicePackage_IdOrderByCreatedAtAsc(packageId))
                                .thenReturn(java.util.List.of(packageResource));
                when(equipmentRepository.findByIdAndProviderId(equipmentId, providerId))
                                .thenReturn(Optional.of(equipment));

                var response = bookingCatalogService.getBookableServicePackage(packageId);

                assertEquals(1, response.resources().size());
                assertEquals(equipmentId, response.resources().get(0).resourceId());
                assertEquals(ResourceType.EQUIPMENT, response.resources().get(0).resourceType());
                assertEquals(false, response.resources().get(0).required());

                verify(equipmentRepository).findByIdAndProviderId(equipmentId, providerId);
        }

        @Test
        void getBookableServicePackage_shouldAllowOptionalInactiveConsumableWithoutStock() {
                UUID packageId = UUID.randomUUID();
                UUID providerId = UUID.randomUUID();
                UUID consumableId = UUID.randomUUID();

                ServicePackage servicePackage = new ServicePackage();
                ReflectionTestUtils.setField(servicePackage, "id", packageId);
                servicePackage.setProviderId(providerId);
                servicePackage.setStatus("ACTIVE");

                PackageResource packageResource = new PackageResource();
                packageResource.setServicePackage(servicePackage);
                packageResource.setResourceType(ResourceType.CONSUMABLE);
                packageResource.setResourceId(consumableId);
                packageResource.setQuantity(2);
                packageResource.setRequired(false);

                Consumable consumable = createConsumable(consumableId, "INACTIVE", 0);

                when(servicePackageRepository.findById(packageId))
                                .thenReturn(Optional.of(servicePackage));
                when(packageResourceRepository
                                .findAllByServicePackage_IdOrderByCreatedAtAsc(packageId))
                                .thenReturn(java.util.List.of(packageResource));
                when(consumableRepository.findByIdAndProviderId(consumableId, providerId))
                                .thenReturn(Optional.of(consumable));

                var response = bookingCatalogService.getBookableServicePackage(packageId);

                assertEquals(1, response.resources().size());
                assertEquals(consumableId, response.resources().get(0).resourceId());
                assertEquals(ResourceType.CONSUMABLE, response.resources().get(0).resourceType());
                assertEquals(2, response.resources().get(0).quantity());
                assertEquals(false, response.resources().get(0).required());

                verify(consumableRepository).findByIdAndProviderId(consumableId, providerId);
        }
        @Test
        void getBookableServicePackage_shouldRejectInactivePackage() {
                UUID packageId = UUID.randomUUID();

                ServicePackage servicePackage = new ServicePackage();
                ReflectionTestUtils.setField(servicePackage, "id", packageId);
                servicePackage.setStatus("INACTIVE");

                when(servicePackageRepository.findById(packageId))
                                .thenReturn(Optional.of(servicePackage));

                assertThrows(
                                ResourceUnavailableException.class,
                                () -> bookingCatalogService.getBookableServicePackage(packageId));

                verify(servicePackageRepository).findById(packageId);
                verifyNoInteractions(
                                packageResourceRepository,
                                creativeSpaceRepository,
                                equipmentRepository,
                                consumableRepository);
        }

        @Test
        void getBookableServicePackage_shouldRejectResourceOwnedByAnotherProvider() {
                UUID packageId = UUID.randomUUID();
                UUID providerId = UUID.randomUUID();
                UUID equipmentId = UUID.randomUUID();

                ServicePackage servicePackage = new ServicePackage();
                ReflectionTestUtils.setField(servicePackage, "id", packageId);
                servicePackage.setProviderId(providerId);
                servicePackage.setStatus("ACTIVE");

                PackageResource packageResource = new PackageResource();
                packageResource.setServicePackage(servicePackage);
                packageResource.setResourceType(ResourceType.EQUIPMENT);
                packageResource.setResourceId(equipmentId);
                packageResource.setQuantity(1);
                packageResource.setRequired(true);

                when(servicePackageRepository.findById(packageId))
                                .thenReturn(Optional.of(servicePackage));
                when(packageResourceRepository
                                .findAllByServicePackage_IdOrderByCreatedAtAsc(packageId))
                                .thenReturn(java.util.List.of(packageResource));
                when(equipmentRepository.findByIdAndProviderId(equipmentId, providerId))
                                .thenReturn(Optional.empty());

                assertThrows(
                                ResourceNotFoundException.class,
                                () -> bookingCatalogService.getBookableServicePackage(packageId));

                verify(equipmentRepository).findByIdAndProviderId(equipmentId, providerId);
        }

        @Test
        void getBookableServicePackage_shouldRejectInsufficientConsumableStock() {
                UUID packageId = UUID.randomUUID();
                UUID providerId = UUID.randomUUID();
                UUID consumableId = UUID.randomUUID();

                ServicePackage servicePackage = new ServicePackage();
                ReflectionTestUtils.setField(servicePackage, "id", packageId);
                servicePackage.setProviderId(providerId);
                servicePackage.setStatus("ACTIVE");

                PackageResource packageResource = new PackageResource();
                packageResource.setServicePackage(servicePackage);
                packageResource.setResourceType(ResourceType.CONSUMABLE);
                packageResource.setResourceId(consumableId);
                packageResource.setQuantity(6);
                packageResource.setRequired(true);

                Consumable consumable = createConsumable(
                                consumableId, "ACTIVE", 5);

                when(servicePackageRepository.findById(packageId))
                                .thenReturn(Optional.of(servicePackage));
                when(packageResourceRepository
                                .findAllByServicePackage_IdOrderByCreatedAtAsc(packageId))
                                .thenReturn(java.util.List.of(packageResource));
                when(consumableRepository.findByIdAndProviderId(consumableId, providerId))
                                .thenReturn(Optional.of(consumable));

                assertThrows(
                                ResourceUnavailableException.class,
                                () -> bookingCatalogService.getBookableServicePackage(packageId));
        }
        // Test fixtures

        private CreativeSpace createCreativeSpace(
                        UUID id,
                        String status,
                        AvailabilityStatus availabilityStatus) {
                CreativeSpace space = new CreativeSpace();

                ReflectionTestUtils.setField(space, "id", id);

                space.setName("FPP Studio");
                space.setDescription("Photography studio");
                space.setHourlyPrice(new BigDecimal("250000.00"));
                space.setStatus(status);
                space.setAvailabilityStatus(availabilityStatus);

                return space;
        }

        private Equipment createEquipment(UUID id, String status) {
                Equipment equipment = new Equipment();

                ReflectionTestUtils.setField(equipment, "id", id);

                equipment.setName("Canon Camera");
                equipment.setDescription("Camera equipment");
                equipment.setRentalPrice(new BigDecimal("500000.00"));
                equipment.setStatus(status);

                return equipment;
        }

        private Consumable createConsumable(
                        UUID id,
                        String status,
                        Integer stockQuantity) {
                Consumable consumable = new Consumable();

                ReflectionTestUtils.setField(consumable, "id", id);

                consumable.setName("Kodak Portra 400");
                consumable.setDescription("35mm film roll");
                consumable.setUnitPrice(new BigDecimal("350000.00"));
                consumable.setUnit("roll");
                consumable.setStatus(status);
                consumable.setStockQuantity(stockQuantity);

                return consumable;
        }
}
