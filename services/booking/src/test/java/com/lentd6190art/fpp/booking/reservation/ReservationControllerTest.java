
package com.lentd6190art.fpp.booking.reservation;

import tools.jackson.databind.ObjectMapper;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationCreateRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationResourceResponse;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationResponse;
import com.lentd6190art.fpp.booking.reservation.dto.ReservationUpdateRequest;

import com.lentd6190art.fpp.booking.security.JwtService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReservationController.class)
@Import(ReservationControllerTest.TestSecurityConfiguration.class)
class ReservationControllerTest {

    private static final UUID RESERVATION_ID = UUID.randomUUID();
    private static final UUID PHOTOGRAPHER_ID = UUID.randomUUID();
    private static final UUID RESOURCE_ID = UUID.randomUUID();
    private static final UUID RESERVATION_RESOURCE_ID = UUID.randomUUID();

    private static final Instant START_TIME = Instant.parse("2026-12-10T08:00:00Z");

    private static final Instant END_TIME = Instant.parse("2026-12-10T10:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ReservationService reservationService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void createReservation_shouldReturnCreated() throws Exception {
        ReservationCreateRequest request = createRequest();
        ReservationResponse response = createResponse();

        when(reservationService.createReservation(any(ReservationCreateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/reservations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(RESERVATION_ID.toString()))
                .andExpect(jsonPath("$.photographerId").value(PHOTOGRAPHER_ID.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(200000.00))
                .andExpect(jsonPath("$.resources[0].resourceId")
                        .value(RESOURCE_ID.toString()));

        verify(reservationService).createReservation(any(ReservationCreateRequest.class));
    }

    @Test
    void createReservation_shouldRejectInvalidRequest() throws Exception {
        String invalidRequest = """
                {
                    "startTime": null,
                    "endTime": "2026-12-10T10:00:00Z",
                    "notes": "Invalid reservation",
                    "resources": []
                }
                """;

        mockMvc.perform(post("/api/reservations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(reservationService);
    }

    @Test
    void getMyReservations_shouldReturnPaginatedResults() throws Exception {
        ReservationResponse response = createResponse();

        Page<ReservationResponse> page = new PageImpl<>(
                List.of(response),
                PageRequest.of(0, 20),
                1);

        when(reservationService.getMyReservations(any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/reservations")
                .param("page", "0")
                .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id")
                        .value(RESERVATION_ID.toString()))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));

        verify(reservationService).getMyReservations(any(Pageable.class));
    }

    @Test
    void getReservationById_shouldReturnReservation() throws Exception {
        when(reservationService.getReservationById(RESERVATION_ID))
                .thenReturn(createResponse());

        mockMvc.perform(get("/api/reservations/{id}", RESERVATION_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(RESERVATION_ID.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.notes").value("Test reservation"));

        verify(reservationService).getReservationById(RESERVATION_ID);
    }

        @Test
        void getReservationAllocations_shouldReturnAllocationHistory() throws Exception {
        ReservationAllocationResponse activeAllocation =
                new ReservationAllocationResponse(
                        UUID.randomUUID(),
                        RESERVATION_ID,
                        RESERVATION_RESOURCE_ID,
                        RESOURCE_ID,
                        ResourceType.EQUIPMENT,
                        2,
                        START_TIME,
                        END_TIME,
                        AllocationStatus.ACTIVE,
                        START_TIME,
                        null);

        ReservationAllocationResponse releasedAllocation =
                new ReservationAllocationResponse(
                        UUID.randomUUID(),
                        RESERVATION_ID,
                        RESERVATION_RESOURCE_ID,
                        RESOURCE_ID,
                        ResourceType.EQUIPMENT,
                        2,
                        START_TIME,
                        END_TIME,
                        AllocationStatus.RELEASED,
                        START_TIME.minusSeconds(3600),
                        START_TIME);

        when(reservationService.getReservationAllocations(RESERVATION_ID))
                .thenReturn(List.of(releasedAllocation, activeAllocation));

        mockMvc.perform(get("/api/reservations/{id}/allocations", RESERVATION_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].status").value("RELEASED"))
                .andExpect(jsonPath("$[0].releasedAt").exists())
                .andExpect(jsonPath("$[1].status").value("ACTIVE"))
                .andExpect(jsonPath("$[1].releasedAt").doesNotExist())
                .andExpect(jsonPath("$[0].resourceId").value(RESOURCE_ID.toString()));

        verify(reservationService).getReservationAllocations(RESERVATION_ID);
        }

    @Test
    void updateReservation_shouldReturnUpdatedReservation() throws Exception {
        ReservationUpdateRequest request = createUpdateRequest();

        ReservationResponse response = createResponse();

        when(reservationService.updateReservation(
                eq(RESERVATION_ID),
                any(ReservationUpdateRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/reservations/{id}", RESERVATION_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(RESERVATION_ID.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"));

        verify(reservationService).updateReservation(
                eq(RESERVATION_ID),
                any(ReservationUpdateRequest.class));
    }

        @Test
        void confirmReservation_shouldReturnConfirmedReservation() throws Exception {
        ReservationResponse response = new ReservationResponse(
                RESERVATION_ID,
                PHOTOGRAPHER_ID,
                ReservationStatus.CONFIRMED,
                START_TIME,
                END_TIME,
                new BigDecimal("200000.00"),
                "Test reservation",
                List.of(createResourceResponse()),
                START_TIME,
                START_TIME);

        when(reservationService.confirmReservation(RESERVATION_ID))
                .thenReturn(response);

        mockMvc.perform(post("/api/reservations/{id}/confirm", RESERVATION_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(RESERVATION_ID.toString()))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        verify(reservationService).confirmReservation(RESERVATION_ID);
        }

    @Test
    void cancelReservation_shouldReturnCancelledReservation() throws Exception {
        ReservationResponse response = new ReservationResponse(
                RESERVATION_ID,
                PHOTOGRAPHER_ID,
                ReservationStatus.CANCELLED,
                START_TIME,
                END_TIME,
                new BigDecimal("200000.00"),
                "Test reservation",
                List.of(createResourceResponse()),
                START_TIME,
                START_TIME);

        when(reservationService.cancelReservation(RESERVATION_ID))
                .thenReturn(response);

        mockMvc.perform(patch("/api/reservations/{id}/cancel", RESERVATION_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(RESERVATION_ID.toString()))
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        verify(reservationService).cancelReservation(RESERVATION_ID);
    }

    private ReservationCreateRequest createRequest() {
        return new ReservationCreateRequest(
                START_TIME,
                END_TIME,
                "Test reservation",
                List.of(new com.lentd6190art.fpp.booking.reservation.dto.ReservationResourceRequest(
                        RESOURCE_ID,
                        ResourceType.EQUIPMENT,
                        1)));
    }

    private ReservationUpdateRequest createUpdateRequest() {
        return new ReservationUpdateRequest(
                START_TIME,
                END_TIME,
                "Updated reservation",
                List.of(new com.lentd6190art.fpp.booking.reservation.dto.ReservationResourceRequest(
                        RESOURCE_ID,
                        ResourceType.EQUIPMENT,
                        1)));
    }

    private ReservationResponse createResponse() {
        return new ReservationResponse(
                RESERVATION_ID,
                PHOTOGRAPHER_ID,
                ReservationStatus.PENDING,
                START_TIME,
                END_TIME,
                new BigDecimal("200000.00"),
                "Test reservation",
                List.of(createResourceResponse()),
                START_TIME,
                START_TIME);
    }

    private ReservationResourceResponse createResourceResponse() {
        return new ReservationResourceResponse(
                RESERVATION_RESOURCE_ID,
                RESOURCE_ID,
                ResourceType.EQUIPMENT,
                1,
                new BigDecimal("100000.00"),
                new BigDecimal("200000.00"));
    }

    @org.springframework.boot.test.context.TestConfiguration
    @org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
    static class TestSecurityConfiguration {

        @org.springframework.context.annotation.Bean
        org.springframework.security.web.SecurityFilterChain testSecurityFilterChain(
                org.springframework.security.config.annotation.web.builders.HttpSecurity http)
                throws Exception {

            return http
                    .csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                    .build();
        }
    }
}
