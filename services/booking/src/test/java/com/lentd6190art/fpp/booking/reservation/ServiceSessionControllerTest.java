package com.lentd6190art.fpp.booking.reservation;

import tools.jackson.databind.ObjectMapper;
import com.lentd6190art.fpp.booking.reservation.dto.ServiceSessionCheckInRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ServiceSessionCheckoutRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ServiceSessionResponse;
import com.lentd6190art.fpp.booking.reservation.dto.SessionResourceResponse;
import com.lentd6190art.fpp.booking.reservation.dto.SessionResourceUsageUpdateRequest;
import com.lentd6190art.fpp.booking.security.JwtService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ServiceSessionController.class)
@Import(ServiceSessionControllerTest.TestSecurityConfiguration.class)
class ServiceSessionControllerTest {

    private static final UUID SESSION_ID = UUID.randomUUID();
    private static final UUID RESERVATION_ID = UUID.randomUUID();
    private static final UUID PROVIDER_ID = UUID.randomUUID();
    private static final UUID SESSION_RESOURCE_ID = UUID.randomUUID();
    private static final UUID ALLOCATION_ID = UUID.randomUUID();
    private static final UUID RESOURCE_ID = UUID.randomUUID();

    private static final String BOOKING_REFERENCE =
            "0123456789ABCDEF0123456789ABCDEF";

    private static final Instant SESSION_START =
            Instant.parse("2026-12-11T08:00:00Z");

    private static final Instant SESSION_END =
            Instant.parse("2026-12-11T09:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ServiceSessionService serviceSessionService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void checkIn_shouldReturnCreated() throws Exception {
        ServiceSessionResponse response =
                createResponse(SessionStatus.IN_PROGRESS, null, null);

        when(serviceSessionService.checkIn(
                any(ServiceSessionCheckInRequest.class)))
                .thenReturn(response);

        String request = """
                {
                    "bookingReference": "%s"
                }
                """.formatted(BOOKING_REFERENCE);

        mockMvc.perform(post("/api/service-sessions/check-in")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(SESSION_ID.toString()))
                .andExpect(jsonPath("$.reservationId")
                        .value(RESERVATION_ID.toString()))
                .andExpect(jsonPath("$.bookingReference")
                        .value(BOOKING_REFERENCE))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        verify(serviceSessionService)
                .checkIn(any(ServiceSessionCheckInRequest.class));
    }

    @Test
    void checkIn_shouldRejectInvalidBookingReference() throws Exception {
        String request = """
                {
                    "bookingReference": "INVALID-REFERENCE"
                }
                """;

        mockMvc.perform(post("/api/service-sessions/check-in")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(serviceSessionService);
    }

    @Test
    void getSession_shouldReturnSessionDetails() throws Exception {
        when(serviceSessionService.getSession(SESSION_ID))
                .thenReturn(createResponse(
                        SessionStatus.IN_PROGRESS, null, null));

        mockMvc.perform(get("/api/service-sessions/{sessionId}", SESSION_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(SESSION_ID.toString()))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.resources.length()").value(1))
                .andExpect(jsonPath("$.resources[0].resourceId")
                        .value(RESOURCE_ID.toString()));

        verify(serviceSessionService).getSession(SESSION_ID);
    }

    @Test
    void updateResourceUsage_shouldReturnUpdatedSession() throws Exception {
        when(serviceSessionService.updateResourceUsage(
                eq(SESSION_ID),
                eq(SESSION_RESOURCE_ID),
                any(SessionResourceUsageUpdateRequest.class)))
                .thenReturn(createResponse(
                        SessionStatus.IN_PROGRESS, null, null));

        String request = """
                {
                    "usageNotes": "Camera used for portrait photography"
                }
                """;

        mockMvc.perform(patch(
                "/api/service-sessions/{sessionId}/resources/{sessionResourceId}",
                SESSION_ID,
                SESSION_RESOURCE_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.resources[0].usageNotes")
                        .value("Camera used for portrait photography"));

        verify(serviceSessionService).updateResourceUsage(
                eq(SESSION_ID),
                eq(SESSION_RESOURCE_ID),
                any(SessionResourceUsageUpdateRequest.class));
    }

    @Test
    void checkout_shouldReturnCompletedSession() throws Exception {
        when(serviceSessionService.checkout(
                eq(SESSION_ID),
                any(ServiceSessionCheckoutRequest.class)))
                .thenReturn(createResponse(
                        SessionStatus.COMPLETED, SESSION_END, 90));

        String request = """
                {
                    "notes": "Session completed successfully",
                    "additionalServices": []
                }
                """;

        mockMvc.perform(post(
                "/api/service-sessions/{sessionId}/checkout",
                SESSION_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(SESSION_ID.toString()))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.actualDurationMinutes").value(90))
                .andExpect(jsonPath("$.sessionEnd").exists());

        verify(serviceSessionService).checkout(
                eq(SESSION_ID),
                any(ServiceSessionCheckoutRequest.class));
    }

    private ServiceSessionResponse createResponse(
            SessionStatus status,
            Instant sessionEnd,
            Integer actualDurationMinutes) {

        SessionResourceResponse resource = new SessionResourceResponse(
                SESSION_RESOURCE_ID,
                ALLOCATION_ID,
                RESOURCE_ID,
                "EQUIPMENT",
                1,
                "Camera used for portrait photography",
                SESSION_START);

        return new ServiceSessionResponse(
                SESSION_ID,
                RESERVATION_ID,
                BOOKING_REFERENCE,
                PROVIDER_ID,
                status,
                SESSION_START,
                sessionEnd,
                actualDurationMinutes,
                "Test service session",
                new BigDecimal("200000.00"),
                List.of(resource),
                List.of(),
                SESSION_START);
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
