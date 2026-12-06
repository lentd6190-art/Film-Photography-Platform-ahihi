package com.lentd6190art.fpp.resource.controller;

import com.lentd6190art.fpp.resource.dto.response.BookingCatalogResponse;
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

@RestController
@RequestMapping("/api/booking-catalog")
@Tag(name = "Booking Catalog", description = "Resource information APIs for the Booking Service")
@SecurityRequirement(name = "bearerAuth")
public class BookingCatalogController {

        private final BookingCatalogService bookingCatalogService;

        public BookingCatalogController(
                        BookingCatalogService bookingCatalogService) {
                this.bookingCatalogService = bookingCatalogService;
        }

        @GetMapping("/{resourceType}/{resourceId}")
        @Operation(summary = "Get a bookable resource", description = """
                        Retrieve basic resource information and pricing
                        for reservation creation.
                        Only resources with eligible basic statuses are returned.
                        Time-slot availability and booking conflicts are validated
                        by separate booking workflows.
                        """)
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Bookable resource retrieved successfully"),
                        @ApiResponse(responseCode = "400", description = "Invalid resource type or resource ID"),
                        @ApiResponse(responseCode = "401", description = "Authentication required or invalid token"),
                        @ApiResponse(responseCode = "403", description = "Photographer access required"),
                        @ApiResponse(responseCode = "404", description = "Resource not found"),
                        @ApiResponse(responseCode = "409", description = "Resource is not available for booking")
        })
        public ResponseEntity<BookingCatalogResponse> getBookableResource(
                        @PathVariable ResourceType resourceType,
                        @PathVariable UUID resourceId) {
                BookingCatalogResponse response = bookingCatalogService.getBookableResource(
                                resourceType,
                                resourceId);

                return ResponseEntity.ok(response);
        }
}