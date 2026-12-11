package com.lentd6190art.fpp.booking.reservation;

import com.lentd6190art.fpp.booking.reservation.dto.ServiceSessionCheckInRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ServiceSessionCheckoutRequest;
import com.lentd6190art.fpp.booking.reservation.dto.ServiceSessionResponse;
import com.lentd6190art.fpp.booking.reservation.dto.SessionResourceUsageUpdateRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/service-sessions")
@Tag(name = "Service Sessions", description = "Service session check-in, tracking and checkout")
@SecurityRequirement(name = "bearerAuth")
public class ServiceSessionController {

    private final ServiceSessionService serviceSessionService;

    public ServiceSessionController(ServiceSessionService serviceSessionService) {
        this.serviceSessionService = serviceSessionService;
    }

    @PostMapping("/check-in")
    @Operation(summary = "Check in using a reservation booking reference")
    public ResponseEntity<ServiceSessionResponse> checkIn(
            @Valid @RequestBody ServiceSessionCheckInRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(serviceSessionService.checkIn(request));
    }

    @GetMapping("/{sessionId}")
    @Operation(summary = "Get service session details")
    public ResponseEntity<ServiceSessionResponse> getSession(
            @PathVariable UUID sessionId) {

        return ResponseEntity.ok(
                serviceSessionService.getSession(sessionId));
    }

    @PatchMapping("/{sessionId}/resources/{sessionResourceId}")
    @Operation(summary = "Update usage notes for an allocated session resource")
    public ResponseEntity<ServiceSessionResponse> updateResourceUsage(
            @PathVariable UUID sessionId,
            @PathVariable UUID sessionResourceId,
            @Valid @RequestBody SessionResourceUsageUpdateRequest request) {

        return ResponseEntity.ok(
                serviceSessionService.updateResourceUsage(
                        sessionId,
                        sessionResourceId,
                        request));
    }

    @PostMapping("/{sessionId}/checkout")
    @Operation(summary = "Check out and complete a service session")
    public ResponseEntity<ServiceSessionResponse> checkout(
            @PathVariable UUID sessionId,
            @Valid @RequestBody ServiceSessionCheckoutRequest request) {

        return ResponseEntity.ok(
                serviceSessionService.checkout(sessionId, request));
    }
}