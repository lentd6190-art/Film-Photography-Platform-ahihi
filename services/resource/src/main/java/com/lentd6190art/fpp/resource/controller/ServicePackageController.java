package com.lentd6190art.fpp.resource.controller;

import com.lentd6190art.fpp.resource.dto.request.ServicePackageRequest;
import com.lentd6190art.fpp.resource.dto.response.PageResponse;
import com.lentd6190art.fpp.resource.dto.response.ServicePackageResponse;
import com.lentd6190art.fpp.resource.service.ServicePackageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/service-packages")
@Validated
@Tag(name = "Service Packages", description = "Provider service package management APIs")
@SecurityRequirement(name = "bearerAuth")
public class ServicePackageController {

    private final ServicePackageService servicePackageService;

    public ServicePackageController(ServicePackageService servicePackageService) {
        this.servicePackageService = servicePackageService;
    }

    @PostMapping
    @Operation(summary = "Create a service package")
    public ResponseEntity<ServicePackageResponse> create(
            @Valid @RequestBody ServicePackageRequest request,
            Authentication authentication
    ) {
        ServicePackageResponse response =
                servicePackageService.createPackage(request, authentication);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    @Operation(summary = "Get current provider's service packages")
    public ResponseEntity<PageResponse<ServicePackageResponse>> getMyPackages(
            Authentication authentication,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        PageResponse<ServicePackageResponse> response =
                servicePackageService.getPackages(page, size, authentication);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get service package details")
    public ResponseEntity<ServicePackageResponse> getById(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        ServicePackageResponse response =
                servicePackageService.getPackage(id, authentication);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a service package")
    public ResponseEntity<ServicePackageResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody ServicePackageRequest request,
            Authentication authentication
    ) {
        ServicePackageResponse response =
                servicePackageService.updatePackage(id, request, authentication);

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate a service package")
    public ResponseEntity<Void> deactivate(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        servicePackageService.deactivatePackage(id, authentication);

        return ResponseEntity.noContent().build();
    }
}
