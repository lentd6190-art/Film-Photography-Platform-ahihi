
package com.lentd6190art.fpp.resource.controller;

import com.lentd6190art.fpp.resource.service.ResourceOwnershipService;

import com.lentd6190art.fpp.resource.service.ServicePackageService;

import com.lentd6190art.fpp.resource.config.JwtService;
import com.lentd6190art.fpp.resource.dto.request.ResourceAvailabilityRequest;
import com.lentd6190art.fpp.resource.dto.response.ResourceAvailabilityResponse;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.service.CreativeSpaceService;
import com.lentd6190art.fpp.resource.service.MaintenanceService;
import com.lentd6190art.fpp.resource.service.ResourceAvailabilityService;
import com.lentd6190art.fpp.resource.service.ResourceService;
import com.lentd6190art.fpp.resource.service.BookingCatalogService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.jwt.secret=VGhpc0lzQVNlY3JldEtleUZvclRlc3RpbmdQdXJwb3Nlc09ubHk=",
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration"
})
class ResourceAvailabilityControllerTest {

    @MockitoBean
    private ResourceOwnershipService resourceOwnershipService;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreativeSpaceService creativeSpaceService;

    @MockitoBean
    private ResourceService resourceService;

    @MockitoBean
    private MaintenanceService maintenanceService;

    @MockitoBean
    private ResourceAvailabilityService resourceAvailabilityService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private BookingCatalogService bookingCatalogService;

    private static final OffsetDateTime START_TIME =
            OffsetDateTime.parse("2026-12-02T09:00:00+07:00");

    private static final OffsetDateTime END_TIME =
            OffsetDateTime.parse("2026-12-02T11:00:00+07:00");

    @Test
    void getAvailability_shouldReturn200() throws Exception {
        UUID resourceId = UUID.randomUUID();
        UUID periodId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();

        ResourceAvailabilityResponse response =
                new ResourceAvailabilityResponse(
                        periodId,
                        null,
                        resourceId,
                        START_TIME,
                        END_TIME,
                        "AVAILABLE",
                        "Available for rental",
                        START_TIME
                );

        when(resourceAvailabilityService.getAvailability(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                any()
        )).thenReturn(List.of(response));

        mockMvc.perform(get(
                        "/api/resources/EQUIPMENT/{id}/availability",
                        resourceId)
                        .with(user(providerId.toString())
                                .roles("SERVICE_PROVIDER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(periodId.toString()))
                .andExpect(jsonPath("$[0].status").value("AVAILABLE"))
                .andExpect(jsonPath("$[0].notes")
                        .value("Available for rental"));

        verify(resourceAvailabilityService).getAvailability(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                any()
        );
    }

    @Test
    void createAvailability_shouldReturn201() throws Exception {
        UUID resourceId = UUID.randomUUID();
        UUID periodId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();

        ResourceAvailabilityResponse response =
                new ResourceAvailabilityResponse(
                        periodId,
                        null,
                        resourceId,
                        START_TIME,
                        END_TIME,
                        "BLOCKED",
                        "Private event",
                        START_TIME
                );

        when(resourceAvailabilityService.createAvailability(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                any(ResourceAvailabilityRequest.class),
                any()
        )).thenReturn(response);

        mockMvc.perform(post(
                        "/api/resources/EQUIPMENT/{id}/availability",
                        resourceId)
                        .with(user(providerId.toString())
                                .roles("SERVICE_PROVIDER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "startTime": "2026-12-02T09:00:00+07:00",
                                    "endTime": "2026-12-02T11:00:00+07:00",
                                    "status": "BLOCKED",
                                    "notes": "Private event"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(periodId.toString()))
                .andExpect(jsonPath("$.status").value("BLOCKED"))
                .andExpect(jsonPath("$.notes").value("Private event"));

        verify(resourceAvailabilityService).createAvailability(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                any(ResourceAvailabilityRequest.class),
                any()
        );
    }

    @Test
    void updateAvailability_shouldReturn200() throws Exception {
        UUID resourceId = UUID.randomUUID();
        UUID periodId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();

        ResourceAvailabilityResponse response =
                new ResourceAvailabilityResponse(
                        periodId,
                        null,
                        resourceId,
                        START_TIME,
                        END_TIME,
                        "AVAILABLE",
                        "Booking reopened",
                        START_TIME
                );

        when(resourceAvailabilityService.updateAvailability(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                eq(periodId),
                any(ResourceAvailabilityRequest.class),
                any()
        )).thenReturn(response);

        mockMvc.perform(put(
                        "/api/resources/EQUIPMENT/{id}/availability/{periodId}",
                        resourceId,
                        periodId)
                        .with(user(providerId.toString())
                                .roles("SERVICE_PROVIDER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "startTime": "2026-12-02T09:00:00+07:00",
                                    "endTime": "2026-12-02T11:00:00+07:00",
                                    "status": "AVAILABLE",
                                    "notes": "Booking reopened"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(periodId.toString()))
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.notes").value("Booking reopened"));

        verify(resourceAvailabilityService).updateAvailability(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                eq(periodId),
                any(ResourceAvailabilityRequest.class),
                any()
        );
    }

    @Test
    void deleteAvailability_shouldReturn204() throws Exception {
        UUID resourceId = UUID.randomUUID();
        UUID periodId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();

        mockMvc.perform(delete(
                        "/api/resources/EQUIPMENT/{id}/availability/{periodId}",
                        resourceId,
                        periodId)
                        .with(user(providerId.toString())
                                .roles("SERVICE_PROVIDER")))
                .andExpect(status().isNoContent());

        verify(resourceAvailabilityService).deleteAvailability(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                eq(periodId),
                any()
        );
    }

    @Test
    void checkAvailability_shouldReturn200AndTrue() throws Exception {
        UUID resourceId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();

        when(resourceAvailabilityService.isAvailable(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                eq(START_TIME),
                eq(END_TIME),
                any()
        )).thenReturn(true);

        mockMvc.perform(get(
                        "/api/resources/EQUIPMENT/{id}/availability/check",
                        resourceId)
                        .with(user(providerId.toString())
                                .roles("SERVICE_PROVIDER"))
                        .param("startTime", START_TIME.toString())
                        .param("endTime", END_TIME.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(true));

        verify(resourceAvailabilityService).isAvailable(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                eq(START_TIME),
                eq(END_TIME),
                any()
        );
    }

    @Test
    void createAvailability_shouldReturn400WhenStartTimeIsMissing()
            throws Exception {
        UUID resourceId = UUID.randomUUID();

        mockMvc.perform(post(
                        "/api/resources/EQUIPMENT/{id}/availability",
                        resourceId)
                        .with(user("test-provider")
                                .roles("SERVICE_PROVIDER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "endTime": "2026-12-02T11:00:00+07:00",
                                    "status": "AVAILABLE"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createAvailability_shouldReturn400WhenEndTimeIsMissing()
            throws Exception {
        UUID resourceId = UUID.randomUUID();

        mockMvc.perform(post(
                        "/api/resources/EQUIPMENT/{id}/availability",
                        resourceId)
                        .with(user("test-provider")
                                .roles("SERVICE_PROVIDER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "startTime": "2026-12-02T09:00:00+07:00",
                                    "status": "AVAILABLE"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createAvailability_shouldReturn400WhenStatusIsInvalid()
            throws Exception {
        UUID resourceId = UUID.randomUUID();

        mockMvc.perform(post(
                        "/api/resources/EQUIPMENT/{id}/availability",
                        resourceId)
                        .with(user("test-provider")
                                .roles("SERVICE_PROVIDER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "startTime": "2026-12-02T09:00:00+07:00",
                                    "endTime": "2026-12-02T11:00:00+07:00",
                                    "status": "INVALID_STATUS"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAvailability_shouldReturn401WhenUserIsNotAuthenticated()
            throws Exception {
        mockMvc.perform(get(
                        "/api/resources/EQUIPMENT/{id}/availability",
                        UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getAvailability_shouldReturn403WhenUserDoesNotHaveProviderRole()
            throws Exception {
        mockMvc.perform(get(
                        "/api/resources/EQUIPMENT/{id}/availability",
                        UUID.randomUUID())
                        .with(user("test-customer").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
    }

    @MockitoBean
    private ServicePackageService servicePackageService;
}
