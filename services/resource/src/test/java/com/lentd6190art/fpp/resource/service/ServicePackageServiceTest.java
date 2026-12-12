package com.lentd6190art.fpp.resource.service;

import com.lentd6190art.fpp.resource.config.ProviderAuthenticationDetails;
import com.lentd6190art.fpp.resource.dto.request.PackageResourceRequest;
import com.lentd6190art.fpp.resource.dto.request.ServicePackageRequest;
import com.lentd6190art.fpp.resource.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.resource.model.Equipment;
import com.lentd6190art.fpp.resource.model.ServicePackage;
import com.lentd6190art.fpp.resource.model.enums.PackageType;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.repository.ConsumableRepository;
import com.lentd6190art.fpp.resource.repository.CreativeSpaceRepository;
import com.lentd6190art.fpp.resource.repository.EquipmentRepository;
import com.lentd6190art.fpp.resource.repository.PackageResourceRepository;
import com.lentd6190art.fpp.resource.repository.ServicePackageRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ServicePackageServiceTest {

        private ServicePackageService service;
        private ServicePackageRepository servicePackageRepository;
        private PackageResourceRepository packageResourceRepository;
        private CreativeSpaceRepository creativeSpaceRepository;
        private EquipmentRepository equipmentRepository;
        private ConsumableRepository consumableRepository;

        @BeforeEach
        void setUp() {
                servicePackageRepository = mock(ServicePackageRepository.class);
                packageResourceRepository = mock(PackageResourceRepository.class);
                creativeSpaceRepository = mock(CreativeSpaceRepository.class);
                equipmentRepository = mock(EquipmentRepository.class);
                consumableRepository = mock(ConsumableRepository.class);

                service = new ServicePackageService(
                                servicePackageRepository,
                                packageResourceRepository,
                                creativeSpaceRepository,
                                equipmentRepository,
                                consumableRepository);

                when(packageResourceRepository
                                .findAllByServicePackage_IdOrderByCreatedAtAsc(any(UUID.class)))
                                .thenReturn(List.of());
        }

        private Authentication authentication(UUID providerId) {
                Authentication authentication = mock(Authentication.class);
                when(authentication.getDetails())
                                .thenReturn(new ProviderAuthenticationDetails(providerId));
                return authentication;
        }

        private ServicePackageRequest validRequest() {
                return new ServicePackageRequest(
                                "Portrait Package",
                                "Professional portrait photography",
                                PackageType.PORTRAIT_PHOTOGRAPHY,
                                new BigDecimal("500000"),
                                120,
                                5,
                                null,
                                List.of("Makeup service"),
                                List.of("portrait.jpg"),
                                "Booking terms",
                                List.of());
        }

        @Test
        void createPackage_shouldAssignProviderAndSavePackage() {
                UUID providerId = UUID.randomUUID();
                UUID packageId = UUID.randomUUID();

                when(servicePackageRepository.save(any(ServicePackage.class)))
                                .thenAnswer(invocation -> {
                                        ServicePackage entity = invocation.getArgument(0);
                                        ReflectionTestUtils.setField(entity, "id", packageId);
                                        return entity;
                                });

                var response = service.createPackage(
                                validRequest(), authentication(providerId));

                assertEquals(packageId, response.id());
                assertEquals(providerId, response.providerId());
                assertEquals("Portrait Package", response.name());
                assertEquals(PackageType.PORTRAIT_PHOTOGRAPHY, response.packageType());
                assertEquals(new BigDecimal("500000"), response.basePrice());
                assertEquals(120, response.durationMinutes());
                assertEquals(5, response.capacity());
                assertEquals("ACTIVE", response.status());

                verify(servicePackageRepository).save(any(ServicePackage.class));
                verify(packageResourceRepository).deleteAllByServicePackage_Id(packageId);
        }

        @Test
        void getPackage_shouldReturnPackageOwnedByProvider() {
                UUID providerId = UUID.randomUUID();
                UUID packageId = UUID.randomUUID();

                ServicePackage entity = new ServicePackage();
                ReflectionTestUtils.setField(entity, "id", packageId);
                entity.setProviderId(providerId);
                entity.setName("My Package");
                entity.setPackageType(PackageType.PRODUCT_PHOTOGRAPHY);
                entity.setBasePrice(new BigDecimal("300000"));
                entity.setDurationMinutes(60);
                entity.setCapacity(2);
                entity.setStatus("ACTIVE");

                when(servicePackageRepository.findByIdAndProviderId(packageId, providerId))
                                .thenReturn(Optional.of(entity));

                var response = service.getPackage(packageId, authentication(providerId));

                assertEquals(packageId, response.id());
                assertEquals(providerId, response.providerId());
                assertEquals("My Package", response.name());

                verify(servicePackageRepository)
                                .findByIdAndProviderId(packageId, providerId);
        }

        @Test
        void getPackage_shouldRejectPackageOwnedByAnotherProvider() {
                UUID providerId = UUID.randomUUID();
                UUID packageId = UUID.randomUUID();

                when(servicePackageRepository.findByIdAndProviderId(packageId, providerId))
                                .thenReturn(Optional.empty());

                assertThrows(
                                ResourceNotFoundException.class,
                                () -> service.getPackage(packageId, authentication(providerId)));

                verify(servicePackageRepository)
                                .findByIdAndProviderId(packageId, providerId);
                verifyNoInteractions(packageResourceRepository);
        }

        @Test
        void getPackages_shouldFilterByProviderAndApplyPagination() {
                UUID providerId = UUID.randomUUID();
                Authentication authentication = authentication(providerId);

                when(servicePackageRepository.findAllByProviderId(
                                eq(providerId), any(PageRequest.class)))
                                .thenReturn(Page.empty(PageRequest.of(1, 5)));

                var response = service.getPackages(1, 5, authentication);

                assertNotNull(response);
                assertNotNull(response.data());
                assertTrue(response.data().isEmpty());
                assertEquals(1, response.pagination().page());
                assertEquals(5, response.pagination().size());

                verify(servicePackageRepository)
                                .findAllByProviderId(eq(providerId), any(PageRequest.class));
        }

        @Test
        void updatePackage_shouldUpdatePackageAndReplaceResources() {
                UUID providerId = UUID.randomUUID();
                UUID packageId = UUID.randomUUID();

                ServicePackage entity = new ServicePackage();
                ReflectionTestUtils.setField(entity, "id", packageId);
                entity.setProviderId(providerId);
                entity.setName("Old Package");
                entity.setPackageType(PackageType.PORTRAIT_PHOTOGRAPHY);
                entity.setBasePrice(new BigDecimal("200000"));
                entity.setDurationMinutes(60);
                entity.setCapacity(2);
                entity.setStatus("ACTIVE");

                ServicePackageRequest request = new ServicePackageRequest(
                                "Updated Package",
                                "Updated description",
                                PackageType.PRODUCT_PHOTOGRAPHY,
                                new BigDecimal("800000"),
                                180,
                                10,
                                null,
                                List.of("Product styling"),
                                List.of("product.jpg"),
                                "Updated terms",
                                List.of());

                when(servicePackageRepository.findByIdAndProviderId(packageId, providerId))
                                .thenReturn(Optional.of(entity));
                when(servicePackageRepository.save(any(ServicePackage.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                var response = service.updatePackage(
                                packageId, request, authentication(providerId));

                assertEquals("Updated Package", response.name());
                assertEquals("Updated description", response.description());
                assertEquals(PackageType.PRODUCT_PHOTOGRAPHY, response.packageType());
                assertEquals(new BigDecimal("800000"), response.basePrice());
                assertEquals(180, response.durationMinutes());
                assertEquals(10, response.capacity());
                assertEquals("ACTIVE", response.status());
                assertEquals(List.of("Product styling"), response.supportingServices());
                assertEquals(List.of("product.jpg"), response.images());

                verify(servicePackageRepository).save(entity);
                verify(packageResourceRepository).deleteAllByServicePackage_Id(packageId);
                verify(packageResourceRepository, never()).saveAll(any());
        }

        @Test
        void updatePackage_shouldRejectPackageOwnedByAnotherProvider() {
                UUID providerId = UUID.randomUUID();
                UUID packageId = UUID.randomUUID();

                when(servicePackageRepository.findByIdAndProviderId(packageId, providerId))
                                .thenReturn(Optional.empty());

                assertThrows(
                                ResourceNotFoundException.class,
                                () -> service.updatePackage(
                                                packageId, validRequest(), authentication(providerId)));

                verify(servicePackageRepository)
                                .findByIdAndProviderId(packageId, providerId);
                verify(servicePackageRepository, never()).save(any(ServicePackage.class));
                verifyNoInteractions(packageResourceRepository);
        }

        @Test
        void deactivatePackage_shouldSetStatusToInactive() {
                UUID providerId = UUID.randomUUID();
                UUID packageId = UUID.randomUUID();

                ServicePackage entity = new ServicePackage();
                ReflectionTestUtils.setField(entity, "id", packageId);
                entity.setProviderId(providerId);
                entity.setName("My Package");
                entity.setStatus("ACTIVE");

                when(servicePackageRepository.findByIdAndProviderId(packageId, providerId))
                                .thenReturn(Optional.of(entity));
                when(servicePackageRepository.save(any(ServicePackage.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                service.deactivatePackage(packageId, authentication(providerId));

                assertEquals("INACTIVE", entity.getStatus());
                verify(servicePackageRepository).save(entity);
        }

        @Test
        void createPackage_shouldRejectResourceOwnedByAnotherProvider() {
                UUID providerId = UUID.randomUUID();
                UUID resourceId = UUID.randomUUID();

                ServicePackageRequest request = new ServicePackageRequest(
                                "Portrait Package",
                                "Description",
                                PackageType.PORTRAIT_PHOTOGRAPHY,
                                new BigDecimal("500000"),
                                120,
                                5,
                                null,
                                List.of(),
                                List.of(),
                                null,
                                List.of(new PackageResourceRequest(
                                                ResourceType.CREATIVE_SPACE,
                                                resourceId,
                                                1,
                                                true)));

                when(creativeSpaceRepository.findByIdAndProviderId(resourceId, providerId))
                                .thenReturn(Optional.empty());

                assertThrows(
                                ResourceNotFoundException.class,
                                () -> service.createPackage(request, authentication(providerId)));

                verify(servicePackageRepository, never()).save(any(ServicePackage.class));
        }

        @Test
        void createPackage_shouldRejectUnavailableEquipment() {
                UUID providerId = UUID.randomUUID();
                UUID equipmentId = UUID.randomUUID();

                Equipment equipment = new Equipment();
                equipment.setName("Canon AE-1");
                equipment.setStatus("MAINTENANCE");
                equipment.setTotalQuantity(2);

                when(equipmentRepository.findByIdAndProviderId(equipmentId, providerId))
                                .thenReturn(Optional.of(equipment));

                ServicePackageRequest request = new ServicePackageRequest(
                                "Portrait Package",
                                "Description",
                                PackageType.PORTRAIT_PHOTOGRAPHY,
                                new BigDecimal("500000"),
                                120,
                                5,
                                null,
                                List.of(),
                                List.of(),
                                null,
                                List.of(new PackageResourceRequest(
                                                ResourceType.EQUIPMENT, equipmentId, 1, true)));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.createPackage(request, authentication(providerId)));

                verify(servicePackageRepository, never()).save(any(ServicePackage.class));
        }

        @Test
        void createPackage_shouldRejectEquipmentQuantityExceedingTotalQuantity() {
                UUID providerId = UUID.randomUUID();
                UUID equipmentId = UUID.randomUUID();

                Equipment equipment = new Equipment();
                equipment.setName("Canon AE-1");
                equipment.setStatus("AVAILABLE");
                equipment.setTotalQuantity(2);

                when(equipmentRepository.findByIdAndProviderId(equipmentId, providerId))
                                .thenReturn(Optional.of(equipment));

                ServicePackageRequest request = new ServicePackageRequest(
                                "Portrait Package",
                                "Description",
                                PackageType.PORTRAIT_PHOTOGRAPHY,
                                new BigDecimal("500000"),
                                120,
                                5,
                                null,
                                List.of(),
                                List.of(),
                                null,
                                List.of(new PackageResourceRequest(
                                                ResourceType.EQUIPMENT, equipmentId, 3, true)));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.createPackage(request, authentication(providerId)));

                verify(servicePackageRepository, never()).save(any(ServicePackage.class));
        }

        @Test
        void createPackage_shouldRejectDuplicateResources() {
                UUID resourceId = UUID.randomUUID();

                PackageResourceRequest resource = new PackageResourceRequest(
                                ResourceType.EQUIPMENT, resourceId, 1, true);

                ServicePackageRequest request = new ServicePackageRequest(
                                "Portrait Package",
                                "Description",
                                PackageType.PORTRAIT_PHOTOGRAPHY,
                                new BigDecimal("500000"),
                                120,
                                5,
                                null,
                                List.of(),
                                List.of(),
                                null,
                                List.of(resource, resource));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.createPackage(
                                                request, authentication(UUID.randomUUID())));

                verifyNoInteractions(servicePackageRepository);
                verifyNoInteractions(equipmentRepository);
        }

        @Test
        void createPackage_shouldRejectNegativePrice() {
                ServicePackageRequest request = new ServicePackageRequest(
                                "Invalid Package",
                                "Description",
                                PackageType.PORTRAIT_PHOTOGRAPHY,
                                new BigDecimal("-1"),
                                120,
                                5,
                                null,
                                List.of(),
                                List.of(),
                                null,
                                List.of());

                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.createPackage(
                                                request, authentication(UUID.randomUUID())));

                verifyNoInteractions(servicePackageRepository);
        }

        @Test
        void createPackage_shouldRejectInvalidProviderAuthentication() {
                Authentication authentication = mock(Authentication.class);
                when(authentication.getDetails()).thenReturn(null);

                assertThrows(
                                AccessDeniedException.class,
                                () -> service.createPackage(validRequest(), authentication));

                verifyNoInteractions(servicePackageRepository);
        }

        @Test
        void getPackages_shouldRejectInvalidPagination() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> service.getPackages(
                                                -1, 10, authentication(UUID.randomUUID())));

                verifyNoInteractions(servicePackageRepository);
        }
}