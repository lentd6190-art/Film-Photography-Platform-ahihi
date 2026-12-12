package com.lentd6190art.fpp.resource.service;

import com.lentd6190art.fpp.resource.config.ProviderAuthenticationDetails;
import com.lentd6190art.fpp.resource.dto.request.ResourceOwnershipItemRequest;
import com.lentd6190art.fpp.resource.dto.request.ResourceOwnershipValidationRequest;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.repository.ConsumableRepository;
import com.lentd6190art.fpp.resource.repository.CreativeSpaceRepository;
import com.lentd6190art.fpp.resource.repository.EquipmentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResourceOwnershipServiceTest {

    @Mock
    private CreativeSpaceRepository creativeSpaceRepository;

    @Mock
    private EquipmentRepository equipmentRepository;

    @Mock
    private ConsumableRepository consumableRepository;

    @InjectMocks
    private ResourceOwnershipService resourceOwnershipService;

    private UUID providerId;
    private UUID creativeSpaceId;
    private UUID equipmentId;
    private UUID consumableId;

    @BeforeEach
    void setUp() {
        providerId = UUID.randomUUID();
        creativeSpaceId = UUID.randomUUID();
        equipmentId = UUID.randomUUID();
        consumableId = UUID.randomUUID();
    }

    @Test
    void validateOwnership_shouldSucceedWhenProviderOwnsAllResources() {
        ResourceOwnershipValidationRequest request = new ResourceOwnershipValidationRequest(
                List.of(
                        new ResourceOwnershipItemRequest(ResourceType.CREATIVE_SPACE, creativeSpaceId),
                        new ResourceOwnershipItemRequest(ResourceType.EQUIPMENT, equipmentId),
                        new ResourceOwnershipItemRequest(ResourceType.CONSUMABLE, consumableId)));

        Authentication authentication = providerAuthentication(providerId);

        when(creativeSpaceRepository.findByIdAndProviderId(creativeSpaceId, providerId))
                .thenReturn(Optional.of(nullSafeCreativeSpacePlaceholder()));

        when(equipmentRepository.findByIdAndProviderId(equipmentId, providerId))
                .thenReturn(Optional.of(nullSafeEquipmentPlaceholder()));

        when(consumableRepository.findByIdAndProviderId(consumableId, providerId))
                .thenReturn(Optional.of(nullSafeConsumablePlaceholder()));

        assertDoesNotThrow(() ->
                resourceOwnershipService.validateOwnership(request, authentication));

        verify(creativeSpaceRepository).findByIdAndProviderId(creativeSpaceId, providerId);
        verify(equipmentRepository).findByIdAndProviderId(equipmentId, providerId);
        verify(consumableRepository).findByIdAndProviderId(consumableId, providerId);
    }

    @Test
    void validateOwnership_shouldRejectWhenProviderDoesNotOwnResource() {
        ResourceOwnershipValidationRequest request = new ResourceOwnershipValidationRequest(
                List.of(new ResourceOwnershipItemRequest(ResourceType.EQUIPMENT, equipmentId)));

        Authentication authentication = providerAuthentication(providerId);

        when(equipmentRepository.findByIdAndProviderId(equipmentId, providerId))
                .thenReturn(Optional.empty());

        assertThrows(
                AccessDeniedException.class,
                () -> resourceOwnershipService.validateOwnership(request, authentication));
    }

    @Test
    void validateOwnership_shouldRejectWhenAuthenticationIsNull() {
        ResourceOwnershipValidationRequest request = new ResourceOwnershipValidationRequest(
                List.of(new ResourceOwnershipItemRequest(ResourceType.EQUIPMENT, equipmentId)));

        assertThrows(
                AccessDeniedException.class,
                () -> resourceOwnershipService.validateOwnership(request, null));

        verifyNoInteractions(
                creativeSpaceRepository,
                equipmentRepository,
                consumableRepository);
    }

    @Test
    void validateOwnership_shouldRejectWhenAuthenticationDetailsAreInvalid() {
        ResourceOwnershipValidationRequest request = new ResourceOwnershipValidationRequest(
                List.of(new ResourceOwnershipItemRequest(ResourceType.EQUIPMENT, equipmentId)));

        Authentication authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        "user-id",
                        null,
                        List.of());

        assertThrows(
                AccessDeniedException.class,
                () -> resourceOwnershipService.validateOwnership(request, authentication));

        verifyNoInteractions(
                creativeSpaceRepository,
                equipmentRepository,
                consumableRepository);
    }

    @Test
    void validateOwnership_shouldRejectWhenProviderIdIsNull() {
        ResourceOwnershipValidationRequest request = new ResourceOwnershipValidationRequest(
                List.of(new ResourceOwnershipItemRequest(ResourceType.EQUIPMENT, equipmentId)));

        Authentication authentication = providerAuthentication(null);

        assertThrows(
                AccessDeniedException.class,
                () -> resourceOwnershipService.validateOwnership(request, authentication));

        verifyNoInteractions(
                creativeSpaceRepository,
                equipmentRepository,
                consumableRepository);
    }

    private Authentication providerAuthentication(UUID authenticatedProviderId) {
        UsernamePasswordAuthenticationToken authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        "provider-user",
                        null,
                        List.of());

        authentication.setDetails(
                new ProviderAuthenticationDetails(authenticatedProviderId));

        return authentication;
    }

    private com.lentd6190art.fpp.resource.model.CreativeSpace nullSafeCreativeSpacePlaceholder() {
        return org.mockito.Mockito.mock(
                com.lentd6190art.fpp.resource.model.CreativeSpace.class);
    }

    private com.lentd6190art.fpp.resource.model.Equipment nullSafeEquipmentPlaceholder() {
        return org.mockito.Mockito.mock(
                com.lentd6190art.fpp.resource.model.Equipment.class);
    }

    private com.lentd6190art.fpp.resource.model.Consumable nullSafeConsumablePlaceholder() {
        return org.mockito.Mockito.mock(
                com.lentd6190art.fpp.resource.model.Consumable.class);
    }
}
