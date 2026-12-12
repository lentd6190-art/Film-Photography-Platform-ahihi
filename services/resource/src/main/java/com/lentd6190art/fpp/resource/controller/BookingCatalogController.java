package com.lentd6190art.fpp.resource.controller;

import com.lentd6190art.fpp.resource.dto.response.BookingCatalogResponse;
import com.lentd6190art.fpp.resource.dto.response.BookingServicePackageResponse;
import com.lentd6190art.fpp.resource.model.enums.ResourceType;
import com.lentd6190art.fpp.resource.service.BookingCatalogService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.time.OffsetDateTime;

@RestController
@RequestMapping("/api/booking-catalog")
@Tag(name = "Booking Catalog", description = "Resource and service package information APIs for the Booking Service")
@SecurityRequirement(name = "bearerAuth")
public class BookingCatalogController {

    private final BookingCatalogService bookingCatalogService;

    public BookingCatalogController(
            BookingCatalogService bookingCatalogService) {
        this.bookingCatalogService = bookingCatalogService;
    }

    @GetMapping("/{resourceType}/{resourceId}")
    @Operation(summary = "Get a bookable resource")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Bookable resource retrieved"),
            @ApiResponse(responseCode = "400", description = "Invalid resource type or ID"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Photographer access required"),
            @ApiResponse(responseCode = "404", description = "Resource not found"),
            @ApiResponse(responseCode = "409", description = "Resource unavailable")
    })
    public ResponseEntity<BookingCatalogResponse> getBookableResource(
            @PathVariable ResourceType resourceType,
            @PathVariable UUID resourceId) {

        return ResponseEntity.ok(
                bookingCatalogService.getBookableResource(resourceType, resourceId));
    }

    @GetMapping("/service-packages/{packageId}")
    @Operation(
            summary = "Get an active service package for reservation",
            description = "Returns the package pricing and associated resources after validating package status, resource ownership and resource configuration.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Service package retrieved"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Photographer access required"),
            @ApiResponse(responseCode = "404", description = "Package or referenced resource not found"),
            @ApiResponse(responseCode = "409", description = "Package or referenced resource unavailable")
    })
    public ResponseEntity<BookingServicePackageResponse> getBookableServicePackage(
            @PathVariable UUID packageId) {

        return ResponseEntity.ok(
                bookingCatalogService.getBookableServicePackage(packageId));
    }

    @GetMapping("/{resourceType}/{resourceId}/availability")
    @Operation(
            summary = "Check resource availability",
            description = "Checks operating hours, blocked periods and maintenance for a booking time slot.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Availability checked"),
            @ApiResponse(responseCode = "400", description = "Invalid time range or resource type"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "404", description = "Resource not found")
    })
    public ResponseEntity<Boolean> checkAvailability(
            @PathVariable ResourceType resourceType,
            @PathVariable UUID resourceId,
            @RequestParam OffsetDateTime startTime,
            @RequestParam OffsetDateTime endTime) {

        return ResponseEntity.ok(
                bookingCatalogService.checkAvailability(
                        resourceType, resourceId, startTime, endTime));
    }
}
