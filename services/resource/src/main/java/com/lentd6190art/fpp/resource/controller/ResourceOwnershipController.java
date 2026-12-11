package com.lentd6190art.fpp.resource.controller;

import com.lentd6190art.fpp.resource.dto.request.ResourceOwnershipValidationRequest;
import com.lentd6190art.fpp.resource.service.ResourceOwnershipService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/internal/resource-ownership")
@Tag(
        name = "Internal Resource Ownership",
        description = "Internal resource ownership validation for service sessions")
@SecurityRequirement(name = "bearerAuth")
public class ResourceOwnershipController {

    private final ResourceOwnershipService resourceOwnershipService;

    public ResourceOwnershipController(
            ResourceOwnershipService resourceOwnershipService) {
        this.resourceOwnershipService = resourceOwnershipService;
    }

    @PostMapping("/validate")
    @Operation(
            summary = "Validate resource ownership",
            description = "Validates that all supplied resources belong to the authenticated service provider.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "All resources belong to the provider"),
            @ApiResponse(responseCode = "400", description = "Invalid resource list"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Provider does not own all resources")
    })
    public ResponseEntity<Void> validateOwnership(
            @Valid @RequestBody ResourceOwnershipValidationRequest request,
            Authentication authentication) {

        resourceOwnershipService.validateOwnership(request, authentication);
        return ResponseEntity.noContent().build();
    }
}
