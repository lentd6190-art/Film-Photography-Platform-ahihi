package com.lentd6190art.fpp.resource.controller;

import com.lentd6190art.fpp.resource.dto.request.ResourceAvailabilityRequest;
import com.lentd6190art.fpp.resource.dto.response.ResourceAvailabilityResponse;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.service.ResourceAvailabilityService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/resources")
@Tag(
        name = "Resource Availability",
        description = "Provider APIs for managing availability and blocking periods of reusable resources"
)
public class ResourceAvailabilityController {

    private final ResourceAvailabilityService availabilityService;

    public ResourceAvailabilityController(
            ResourceAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping("/{type}/{id}/availability")
    @Operation(
            summary = "Get resource availability periods",
            description = "Retrieve all availability and blocked periods of an equipment or creative space owned by the authenticated provider."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Availability periods retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid resource type"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Provider access required"),
            @ApiResponse(responseCode = "404", description = "Resource not found")
    })
    public ResponseEntity<List<ResourceAvailabilityResponse>> getAvailability(

            @Parameter(
                name = "type",
                description = "Reusable resource type",
                schema = @Schema(
                        type = "string",
                        allowableValues = {"CREATIVE_SPACE", "EQUIPMENT"}
                )
        )
            @PathVariable ResourceType type,
            @PathVariable UUID id,
            Authentication authentication) {

        List<ResourceAvailabilityResponse> response =
                availabilityService.getAvailability(type, id, authentication);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{type}/{id}/availability")
    @Operation(
            summary = "Create an availability or blocked period",
            description = "Create an AVAILABLE or BLOCKED time period for an equipment or creative space."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Availability period created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid time range, status or overlapping period"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Provider access required"),
            @ApiResponse(responseCode = "404", description = "Resource not found")
    })
    public ResponseEntity<ResourceAvailabilityResponse> createAvailability(
            @Parameter(
                name = "type",
                description = "Reusable resource type",
                schema = @Schema(
                        type = "string",
                        allowableValues = {"CREATIVE_SPACE", "EQUIPMENT"}
                )
        )
            @PathVariable ResourceType type,
            @PathVariable UUID id,
            @Valid @RequestBody ResourceAvailabilityRequest request,
            Authentication authentication) {

        ResourceAvailabilityResponse response =
                availabilityService.createAvailability(
                        type,
                        id,
                        request,
                        authentication
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PutMapping("/{type}/{id}/availability/{periodId}")
    @Operation(
            summary = "Update an availability period",
            description = "Update the time range, status or notes of an existing availability period."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Availability period updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid time range, status or overlapping period"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Provider access required"),
            @ApiResponse(responseCode = "404", description = "Resource or availability period not found")
    })
    public ResponseEntity<ResourceAvailabilityResponse> updateAvailability(
            @Parameter(
                name = "type",
                description = "Reusable resource type",
                schema = @Schema(
                        type = "string",
                        allowableValues = {"CREATIVE_SPACE", "EQUIPMENT"}
                )
        )
        @PathVariable ResourceType type,
            @PathVariable UUID id,
            @PathVariable UUID periodId,
            @Valid @RequestBody ResourceAvailabilityRequest request,
            Authentication authentication) {

        ResourceAvailabilityResponse response =
                availabilityService.updateAvailability(
                        type,
                        id,
                        periodId,
                        request,
                        authentication
                );

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{type}/{id}/availability/{periodId}")
    @Operation(
            summary = "Delete an availability period or unblock a resource",
            description = "Delete an existing availability period. Deleting a BLOCKED period unblocks that time range."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Availability period deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Provider access required"),
            @ApiResponse(responseCode = "404", description = "Resource or availability period not found")
    })
    public ResponseEntity<Void> deleteAvailability(
            @Parameter(
                    name = "type",
                    description = "Reusable resource type",
                    schema = @Schema(
                            type = "string",
                            allowableValues = {"CREATIVE_SPACE", "EQUIPMENT"}
                    )
            )
            @PathVariable ResourceType type,
            @PathVariable UUID id,
            @PathVariable UUID periodId,
            Authentication authentication) {

        availabilityService.deleteAvailability(
                type,
                id,
                periodId,
                authentication
        );

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{type}/{id}/availability/check")
    @Operation(
            summary = "Check resource availability",
            description = "Check whether the requested time range is available, considering resource status, availability periods, creative space operating hours, blocked periods and active maintenance."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Availability check completed"),
            @ApiResponse(responseCode = "400", description = "Invalid time range or resource type"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Provider access required"),
            @ApiResponse(responseCode = "404", description = "Resource not found")
    })
    public ResponseEntity<Boolean> checkAvailability(
                @Parameter(
                        name = "type",
                        description = "Reusable resource type",
                        schema = @Schema(
                                type = "string",
                                allowableValues = {"CREATIVE_SPACE", "EQUIPMENT"}
                        )
                )
            @PathVariable ResourceType type,
            @PathVariable UUID id,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime startTime,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime endTime,
            Authentication authentication) {

        boolean available = availabilityService.isAvailable(
                type,
                id,
                startTime,
                endTime,
                authentication
        );

        return ResponseEntity.ok(available);
    }
}
