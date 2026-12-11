
package com.lentd6190art.fpp.resource.controller;

import com.lentd6190art.fpp.resource.service.ResourceOwnershipService;

import com.lentd6190art.fpp.resource.service.ServicePackageService;

import com.lentd6190art.fpp.resource.config.JwtService;
import com.lentd6190art.fpp.resource.dto.request.MaintenanceRecordRequest;
import com.lentd6190art.fpp.resource.dto.request.MaintenanceStatusUpdateRequest;
import com.lentd6190art.fpp.resource.dto.response.MaintenanceRecordResponse;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.service.MaintenanceService;
import com.lentd6190art.fpp.resource.service.ResourceAvailabilityService;
import com.lentd6190art.fpp.resource.service.CreativeSpaceService;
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

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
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
class MaintenanceControllerTest {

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

    @Test
    void createMaintenance_shouldReturn201() throws Exception {
        UUID resourceId = UUID.randomUUID();
        UUID maintenanceId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();

        OffsetDateTime scheduledAt = OffsetDateTime.now().plusDays(1);
        OffsetDateTime scheduledEndAt = scheduledAt.plusHours(2);

        MaintenanceRecordResponse response = new MaintenanceRecordResponse(
                maintenanceId,
                resourceId,
                null,
                "CLEANING",
                "Clean and inspect camera",
                scheduledAt,
                scheduledEndAt,
                null,
                "SCHEDULED",
                "Routine maintenance",
                new BigDecimal("100.00"),
                OffsetDateTime.now()
        );

        when(maintenanceService.createMaintenance(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                any(MaintenanceRecordRequest.class),
                any()
        )).thenReturn(response);

        mockMvc.perform(post(
                        "/api/resources/EQUIPMENT/{id}/maintenance", resourceId)
                        .with(user(providerId.toString()).roles("SERVICE_PROVIDER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "maintenanceType": "CLEANING",
                                    "description": "Clean and inspect camera",
                                    "scheduledAt": "2026-12-02T09:00:00+07:00",
                                    "scheduledEndAt": "2026-12-02T11:00:00+07:00",
                                    "reason": "Routine maintenance",
                                    "cost": 100.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(maintenanceId.toString()))
                .andExpect(jsonPath("$.maintenanceType").value("CLEANING"))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        verify(maintenanceService).createMaintenance(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                any(MaintenanceRecordRequest.class),
                any()
        );
    }

    @Test
    void updateMaintenanceStatus_shouldReturn200() throws Exception {
        UUID resourceId = UUID.randomUUID();
        UUID maintenanceId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();

        OffsetDateTime scheduledAt = OffsetDateTime.now().plusDays(1);

        MaintenanceRecordResponse response = new MaintenanceRecordResponse(
                maintenanceId,
                resourceId,
                null,
                "CLEANING",
                "Camera maintenance",
                scheduledAt,
                scheduledAt.plusHours(2),
                null,
                "IN_PROGRESS",
                "Routine maintenance",
                new BigDecimal("100.00"),
                OffsetDateTime.now()
        );

        when(maintenanceService.updateMaintenanceStatus(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                eq(maintenanceId),
                any(MaintenanceStatusUpdateRequest.class),
                any()
        )).thenReturn(response);

        mockMvc.perform(put(
                        "/api/resources/EQUIPMENT/{id}/maintenance/{maintenanceId}/status",
                        resourceId,
                        maintenanceId)
                        .with(user(providerId.toString()).roles("SERVICE_PROVIDER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "status": "IN_PROGRESS"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        verify(maintenanceService).updateMaintenanceStatus(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                eq(maintenanceId),
                any(MaintenanceStatusUpdateRequest.class),
                any()
        );
    }

    @Test
    void getMaintenanceHistory_shouldReturn200() throws Exception {
        UUID resourceId = UUID.randomUUID();
        UUID maintenanceId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();

        OffsetDateTime scheduledAt = OffsetDateTime.now().plusDays(1);

        MaintenanceRecordResponse response = new MaintenanceRecordResponse(
                maintenanceId,
                resourceId,
                null,
                "REPAIR",
                "Repair camera shutter",
                scheduledAt,
                null,
                null,
                "SCHEDULED",
                "Shutter malfunction",
                new BigDecimal("250.00"),
                OffsetDateTime.now()
        );

        when(maintenanceService.getMaintenanceHistory(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                any()
        )).thenReturn(List.of(response));

        mockMvc.perform(get(
                        "/api/resources/EQUIPMENT/{id}/maintenance", resourceId)
                        .with(user(providerId.toString()).roles("SERVICE_PROVIDER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(maintenanceId.toString()))
                .andExpect(jsonPath("$[0].maintenanceType").value("REPAIR"));

        verify(maintenanceService).getMaintenanceHistory(
                eq(ResourceType.EQUIPMENT),
                eq(resourceId),
                any()
        );
    }

    @Test
    void createMaintenance_shouldReturn400WhenRequestIsInvalid() throws Exception {
        UUID resourceId = UUID.randomUUID();

        mockMvc.perform(post(
                        "/api/resources/EQUIPMENT/{id}/maintenance", resourceId)
                        .with(user("test-provider").roles("SERVICE_PROVIDER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "maintenanceType": "",
                                    "scheduledAt": null,
                                    "reason": "",
                                    "cost": -10
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateMaintenanceStatus_shouldReturn400WhenStatusIsInvalid() throws Exception {
        UUID resourceId = UUID.randomUUID();
        UUID maintenanceId = UUID.randomUUID();

        mockMvc.perform(put(
                        "/api/resources/EQUIPMENT/{id}/maintenance/{maintenanceId}/status",
                        resourceId,
                        maintenanceId)
                        .with(user("test-provider").roles("SERVICE_PROVIDER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "status": "INVALID_STATUS"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMaintenanceHistory_shouldReturn401WhenUserIsNotAuthenticated() throws Exception {
        mockMvc.perform(get(
                        "/api/resources/EQUIPMENT/{id}/maintenance",
                        UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getMaintenanceHistory_shouldReturn403WhenUserDoesNotHaveProviderRole() throws Exception {
        mockMvc.perform(get(
                        "/api/resources/EQUIPMENT/{id}/maintenance",
                        UUID.randomUUID())
                        .with(user("test-customer").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
    }

    @MockitoBean
    private ServicePackageService servicePackageService;
}
