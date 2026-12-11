
package com.lentd6190art.fpp.resource.controller;

import com.lentd6190art.fpp.resource.service.ServicePackageService;
import com.lentd6190art.fpp.resource.service.ResourceOwnershipService;
import com.lentd6190art.fpp.resource.dto.request.ResourceOwnershipValidationRequest;

import com.lentd6190art.fpp.resource.dto.response.BookingCatalogResponse;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.service.BookingCatalogService;
import com.lentd6190art.fpp.resource.service.CreativeSpaceService;
import com.lentd6190art.fpp.resource.service.ResourceService;
import com.lentd6190art.fpp.resource.service.MaintenanceService;
import com.lentd6190art.fpp.resource.service.ResourceAvailabilityService;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.jwt.secret=VGhpc0lzQVNlY3JldEtleUZvclRlc3RpbmdQdXJwb3Nlc09ubHk=",
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration"
})
class BookingCatalogControllerSecurityTest {

    private static final String TEST_SECRET = "VGhpc0lzQVNlY3JldEtleUZvclRlc3RpbmdQdXJwb3Nlc09ubHk=";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookingCatalogService bookingCatalogService;

    @MockitoBean
    private CreativeSpaceService creativeSpaceService;

    @MockitoBean
    private ResourceService resourceService;

    @MockitoBean
    private MaintenanceService maintenanceService;

    @MockitoBean
    private ResourceAvailabilityService resourceAvailabilityService;

    @Test
    void getBookableResource_shouldReturn401WhenTokenIsMissing() throws Exception {
        UUID resourceId = UUID.randomUUID();

        mockMvc.perform(
                get("/api/booking-catalog/EQUIPMENT/{resourceId}", resourceId)).andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingCatalogService);
    }

    @Test
    void getBookableResource_shouldReturn401WhenTokenIsInvalid() throws Exception {
        UUID resourceId = UUID.randomUUID();

        mockMvc.perform(
                get("/api/booking-catalog/EQUIPMENT/{resourceId}", resourceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.value"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingCatalogService);
    }

    @Test
    void getBookableResource_shouldReturn403WhenUserIsNotPhotographer() throws Exception {
        UUID resourceId = UUID.randomUUID();

        String token = generateToken(
                UUID.randomUUID(),
                "SERVICE_PROVIDER");

        mockMvc.perform(
                get("/api/booking-catalog/EQUIPMENT/{resourceId}", resourceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookingCatalogService);
    }

    @Test
    void getBookableResource_shouldReturn200WhenPhotographerTokenIsValid() throws Exception {
        UUID resourceId = UUID.randomUUID();
        UUID photographerId = UUID.randomUUID();

        String token = generateToken(photographerId, "PHOTOGRAPHER");

        BookingCatalogResponse response = new BookingCatalogResponse(
                resourceId,
                ResourceType.EQUIPMENT,
                "Canon AE-1",
                "Film camera",
                new BigDecimal("250000"),
                BookingCatalogResponse.PricingUnit.BOOKING,
                1,
                null);

        when(bookingCatalogService.getBookableResource(
                ResourceType.EQUIPMENT,
                resourceId)).thenReturn(response);

        mockMvc.perform(
                get("/api/booking-catalog/EQUIPMENT/{resourceId}", resourceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(resourceId.toString()))
                .andExpect(jsonPath("$.resourceType").value("EQUIPMENT"))
                .andExpect(jsonPath("$.name").value("Canon AE-1"))
                .andExpect(jsonPath("$.unitPrice").value(250000))
                .andExpect(jsonPath("$.pricingUnit").value("BOOKING"))
                .andExpect(jsonPath("$.availableQuantity").value(1));

        verify(bookingCatalogService).getBookableResource(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId));
    }

    @Test
    void getBookableResource_shouldReturn404WhenResourceDoesNotExist() throws Exception {
        UUID resourceId = UUID.randomUUID();

        String token = generateToken(
                UUID.randomUUID(),
                "PHOTOGRAPHER");

        when(bookingCatalogService.getBookableResource(
                ResourceType.EQUIPMENT,
                resourceId)).thenThrow(
                        new com.lentd6190art.fpp.resource.exception.ResourceNotFoundException(
                                "Equipment not found: " + resourceId));

        mockMvc.perform(
                get("/api/booking-catalog/EQUIPMENT/{resourceId}", resourceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(
                        "Equipment not found: " + resourceId));
    }

    @Test
    void getBookableResource_shouldReturn409WhenResourceIsUnavailable() throws Exception {
        UUID resourceId = UUID.randomUUID();

        String token = generateToken(
                UUID.randomUUID(),
                "PHOTOGRAPHER");

        when(bookingCatalogService.getBookableResource(
                ResourceType.EQUIPMENT,
                resourceId)).thenThrow(
                        new com.lentd6190art.fpp.resource.exception.ResourceUnavailableException(
                                "Equipment is not available for booking"));

        mockMvc.perform(
                get("/api/booking-catalog/EQUIPMENT/{resourceId}", resourceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "Equipment is not available for booking"));
    }

    @Test
    void validateResourceOwnership_shouldReturn401WhenTokenIsMissing() throws Exception {
        mockMvc.perform(
                post("/api/internal/resource-ownership/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"resources":[{"resourceType":"EQUIPMENT","resourceId":"00000000-0000-0000-0000-000000000001"}]}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(resourceOwnershipService);
    }

    @Test
    void validateResourceOwnership_shouldReturn403WhenUserIsPhotographer() throws Exception {
        String token = generateToken(UUID.randomUUID(), "PHOTOGRAPHER");

        mockMvc.perform(
                post("/api/internal/resource-ownership/validate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"resources":[{"resourceType":"EQUIPMENT","resourceId":"00000000-0000-0000-0000-000000000001"}]}
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(resourceOwnershipService);
    }

    @Test
    void validateResourceOwnership_shouldReturn204WhenProviderTokenIsValid() throws Exception {
        UUID providerUserId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();
        String token = generateProviderToken(providerUserId, providerId);

        mockMvc.perform(
                post("/api/internal/resource-ownership/validate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"resources":[{"resourceType":"EQUIPMENT","resourceId":"00000000-0000-0000-0000-000000000001"}]}
                                """))
                .andExpect(status().isNoContent());

        verify(resourceOwnershipService).validateOwnership(
                any(ResourceOwnershipValidationRequest.class),
                any(Authentication.class));
    }

    private String generateProviderToken(UUID userId, UUID providerId) {
        SecretKey secretKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(TEST_SECRET));

        Instant now = Instant.now();

        return Jwts.builder()
                .subject(userId.toString())
                .claim("roles", List.of("SERVICE_PROVIDER"))
                .claim("providerId", providerId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(secretKey)
                .compact();
    }
    private String generateToken(UUID userId, String role) {
        SecretKey secretKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(TEST_SECRET));

        Instant now = Instant.now();

        return Jwts.builder()
                .subject(userId.toString())
                .claim("roles", List.of(role))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(secretKey)
                .compact();
    }

    @MockitoBean
    private ServicePackageService servicePackageService;

    @MockitoBean
    private ResourceOwnershipService resourceOwnershipService;
}
