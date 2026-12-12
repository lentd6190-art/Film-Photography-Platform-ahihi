package com.lentd6190art.fpp.resource.controller;

import com.lentd6190art.fpp.resource.service.ResourceOwnershipService;

import com.lentd6190art.fpp.resource.dto.request.ServicePackageRequest;
import com.lentd6190art.fpp.resource.dto.response.PageResponse;
import com.lentd6190art.fpp.resource.dto.response.PaginationMetadata;
import com.lentd6190art.fpp.resource.dto.response.ServicePackageResponse;
import com.lentd6190art.fpp.resource.model.enums.PackageType;
import com.lentd6190art.fpp.resource.service.BookingCatalogService;
import com.lentd6190art.fpp.resource.service.CreativeSpaceService;
import com.lentd6190art.fpp.resource.service.ResourceService;
import com.lentd6190art.fpp.resource.service.MaintenanceService;
import com.lentd6190art.fpp.resource.service.ResourceAvailabilityService;
import com.lentd6190art.fpp.resource.service.ServicePackageService;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.jwt.secret=VGhpc0lzQVNlY3JldEtleUZvclRlc3RpbmdQdXJwb3Nlc09ubHk=",
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration"
})
class ServicePackageControllerTest {

    @MockitoBean
    private ResourceOwnershipService resourceOwnershipService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ServicePackageService servicePackageService;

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

    private ServicePackageRequest createValidRequest() {
        return new ServicePackageRequest(
                "Portrait Basic",
                "Basic portrait photography package",
                PackageType.PORTRAIT_PHOTOGRAPHY,
                new BigDecimal("500000"),
                60,
                2,
                "ACTIVE",
                List.of("Professional lighting"),
                List.of("https://example.com/portrait.jpg"),
                "Booking must be made in advance",
                List.of()
        );
    }

    private ServicePackageResponse createValidResponse() {
        OffsetDateTime now = OffsetDateTime.now();
        return new ServicePackageResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Portrait Basic",
                "Basic portrait photography package",
                PackageType.PORTRAIT_PHOTOGRAPHY,
                new BigDecimal("500000"),
                60,
                2,
                "ACTIVE",
                List.of("Professional lighting"),
                List.of("https://example.com/portrait.jpg"),
                "Booking must be made in advance",
                List.of(),
                now,
                now
        );
    }

    @Test
    void create_withoutAuthentication_shouldReturn401() throws Exception {
        mockMvc.perform(post("/api/service-packages")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createValidRequest())))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(servicePackageService);
    }

    @Test
    void create_withWrongRole_shouldReturn403() throws Exception {
        mockMvc.perform(post("/api/service-packages")
                        .with(user("test-user").roles("USER"))
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createValidRequest())))
                .andExpect(status().isForbidden());

        verifyNoInteractions(servicePackageService);
    }

    @Test
    void create_withValidRequest_shouldReturn201Created() throws Exception {
        ServicePackageResponse response = createValidResponse();

        when(servicePackageService.createPackage(
                any(ServicePackageRequest.class), any()))
                .thenReturn(response);

        mockMvc.perform(post("/api/service-packages")
                        .with(user("test-provider").roles("SERVICE_PROVIDER"))
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createValidRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(response.id().toString()))
                .andExpect(jsonPath("$.name").value("Portrait Basic"))
                .andExpect(jsonPath("$.packageType").value("PORTRAIT_PHOTOGRAPHY"))
                .andExpect(jsonPath("$.basePrice").value(500000))
                .andExpect(jsonPath("$.durationMinutes").value(60));

        verify(servicePackageService).createPackage(
                any(ServicePackageRequest.class), any());
    }

    @Test
    void create_withInvalidRequest_shouldReturn400BadRequest() throws Exception {
        ServicePackageRequest invalidRequest = new ServicePackageRequest(
                "",
                "Invalid package",
                PackageType.PORTRAIT_PHOTOGRAPHY,
                new BigDecimal("-1"),
                0,
                -1,
                "ACTIVE",
                List.of(),
                List.of(),
                null,
                List.of()
        );

        mockMvc.perform(post("/api/service-packages")
                        .with(user("test-provider").roles("SERVICE_PROVIDER"))
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(servicePackageService);
    }

    @Test
    void getMyPackages_withAuthentication_shouldReturn200() throws Exception {
        ServicePackageResponse response = createValidResponse();

        PageResponse<ServicePackageResponse> pageResponse = new PageResponse<>(
                List.of(response),
                new PaginationMetadata(0, 10, 1, 1, false, false)
        );

        when(servicePackageService.getPackages(eq(0), eq(10), any()))
                .thenReturn(pageResponse);

        mockMvc.perform(get("/api/service-packages")
                        .with(user("test-provider").roles("SERVICE_PROVIDER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Portrait Basic"))
                .andExpect(jsonPath("$.pagination.page").value(0))
                .andExpect(jsonPath("$.pagination.size").value(10))
                .andExpect(jsonPath("$.pagination.totalElements").value(1));
    }

    @Test
    void getMyPackages_withInvalidPage_shouldReturn400() throws Exception {
        mockMvc.perform(get("/api/service-packages")
                        .param("page", "-1")
                        .with(user("test-provider").roles("SERVICE_PROVIDER")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(servicePackageService);
    }

    @Test
    void getMyPackages_withOversizedPageSize_shouldReturn400() throws Exception {
        mockMvc.perform(get("/api/service-packages")
                        .param("size", "101")
                        .with(user("test-provider").roles("SERVICE_PROVIDER")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(servicePackageService);
    }

    @Test
    void getById_withAuthentication_shouldReturn200() throws Exception {
        ServicePackageResponse response = createValidResponse();

        when(servicePackageService.getPackage(eq(response.id()), any()))
                .thenReturn(response);

        mockMvc.perform(get("/api/service-packages/{id}", response.id())
                        .with(user("test-provider").roles("SERVICE_PROVIDER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(response.id().toString()))
                .andExpect(jsonPath("$.name").value("Portrait Basic"));
    }

    @Test
    void update_withValidRequest_shouldReturn200() throws Exception {
        ServicePackageResponse response = createValidResponse();

        when(servicePackageService.updatePackage(
                eq(response.id()), any(ServicePackageRequest.class), any()))
                .thenReturn(response);

        mockMvc.perform(put("/api/service-packages/{id}", response.id())
                        .with(user("test-provider").roles("SERVICE_PROVIDER"))
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createValidRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(response.id().toString()))
                .andExpect(jsonPath("$.name").value("Portrait Basic"));

        verify(servicePackageService).updatePackage(
                eq(response.id()), any(ServicePackageRequest.class), any());
    }

    @Test
    void deactivate_withAuthentication_shouldReturn204() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/service-packages/{id}", id)
                        .with(user("test-provider").roles("SERVICE_PROVIDER")))
                .andExpect(status().isNoContent());

        verify(servicePackageService).deactivatePackage(eq(id), any());
    }
}
