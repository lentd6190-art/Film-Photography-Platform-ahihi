package com.lentd6190art.fpp.resource.controller;

import com.lentd6190art.fpp.resource.dto.request.MaintenanceRecordRequest;
import com.lentd6190art.fpp.resource.dto.request.MaintenanceStatusUpdateRequest;
import com.lentd6190art.fpp.resource.dto.response.MaintenanceRecordResponse;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.service.MaintenanceService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/resources")
@Tag(
        name = "Resource Maintenance",
        description = "Provider APIs for managing maintenance records of reusable resources"
)
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    public MaintenanceController(MaintenanceService maintenanceService) {
        this.maintenanceService = maintenanceService;
    }

    @PostMapping("/{type}/{id}/maintenance")
    @Operation(
            summary = "Create a maintenance record",
            description = "Schedule maintenance for an equipment or creative space owned by the authenticated provider."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Maintenance record created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid maintenance data or unsupported resource type"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Provider access required"),
            @ApiResponse(responseCode = "404", description = "Resource not found")
    })
    public ResponseEntity<MaintenanceRecordResponse> createMaintenance(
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
            @Valid @RequestBody MaintenanceRecordRequest request,
            Authentication authentication) {

        MaintenanceRecordResponse response = maintenanceService.createMaintenance(
                type,
                id,
                request,
                authentication
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PutMapping("/{type}/{id}/maintenance/{maintenanceId}/status")
    @Operation(
            summary = "Update maintenance status",
            description = "Update the status of a maintenance record belonging to the specified resource."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Maintenance status updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid maintenance status or resource type"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Provider access required"),
            @ApiResponse(responseCode = "404", description = "Resource or maintenance record not found")
    })
    public ResponseEntity<MaintenanceRecordResponse> updateMaintenanceStatus(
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
            @PathVariable UUID maintenanceId,
            @Valid @RequestBody MaintenanceStatusUpdateRequest request,
            Authentication authentication) {

        MaintenanceRecordResponse response = maintenanceService.updateMaintenanceStatus(
                type,
                id,
                maintenanceId,
                request,
                authentication
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{type}/{id}/maintenance")
    @Operation(
            summary = "Get maintenance history",
            description = "Retrieve maintenance records for an equipment or creative space owned by the authenticated provider, ordered by scheduled time."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Maintenance history retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid resource type"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Provider access required"),
            @ApiResponse(responseCode = "404", description = "Resource not found")
    })
    public ResponseEntity<List<MaintenanceRecordResponse>> getMaintenanceHistory(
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

        List<MaintenanceRecordResponse> response =
                maintenanceService.getMaintenanceHistory(type, id, authentication);

        return ResponseEntity.ok(response);
    }
}