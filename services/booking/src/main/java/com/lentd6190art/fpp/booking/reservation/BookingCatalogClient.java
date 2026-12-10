package com.lentd6190art.fpp.booking.reservation;

import com.lentd6190art.fpp.booking.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.booking.exception.ResourceUnavailableException;
import com.lentd6190art.fpp.booking.reservation.dto.BookingCatalogResponse;
import com.lentd6190art.fpp.booking.reservation.dto.BookingServicePackageResponse;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.client.RestClient;

import java.time.OffsetDateTime;
import java.util.UUID;

@Component
public class BookingCatalogClient {

    private final RestClient restClient;

    public BookingCatalogClient(
            @Value("${app.resource-service.base-url}") String baseUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public BookingCatalogResponse getResource(
            ResourceType resourceType,
            UUID resourceId) {

        return restClient.get()
                .uri(
                        "/api/booking-catalog/{resourceType}/{resourceId}",
                        resourceType.name(),
                        resourceId)
                .header(HttpHeaders.AUTHORIZATION, getAuthorizationHeader())
                .retrieve()
                .onStatus(
                        status -> status.value() == HttpStatus.NOT_FOUND.value(),
                        (request, response) -> {
                            throw new ResourceNotFoundException(
                                    "Requested resource was not found");
                        })
                .onStatus(
                        status -> status.value() == HttpStatus.CONFLICT.value(),
                        (request, response) -> {
                            throw new ResourceUnavailableException(
                                    "Requested resource is currently unavailable");
                        })
                .body(BookingCatalogResponse.class);
    }

    public BookingServicePackageResponse getServicePackage(UUID packageId) {

        if (packageId == null) {
            throw new IllegalArgumentException("Service package ID is required");
        }

        return restClient.get()
                .uri("/api/booking-catalog/service-packages/{packageId}", packageId)
                .header(HttpHeaders.AUTHORIZATION, getAuthorizationHeader())
                .retrieve()
                .onStatus(
                        status -> status.value() == HttpStatus.NOT_FOUND.value(),
                        (request, response) -> {
                            throw new ResourceNotFoundException(
                                    "Service package or referenced resource was not found");
                        })
                .onStatus(
                        status -> status.value() == HttpStatus.CONFLICT.value(),
                        (request, response) -> {
                            throw new ResourceUnavailableException(
                                    "Service package or one of its resources is unavailable");
                        })
                .body(BookingServicePackageResponse.class);
    }

    public boolean checkAvailability(
            ResourceType resourceType,
            UUID resourceId,
            OffsetDateTime startTime,
            OffsetDateTime endTime) {

        try {
            Boolean available = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/booking-catalog/{resourceType}/{resourceId}/availability")
                            .queryParam("startTime", startTime)
                            .queryParam("endTime", endTime)
                            .build(resourceType.name(), resourceId))
                    .header(HttpHeaders.AUTHORIZATION, getAuthorizationHeader())
                    .retrieve()
                    .onStatus(
                            status -> status.value() == HttpStatus.NOT_FOUND.value(),
                            (request, response) -> {
                                throw new ResourceNotFoundException(
                                        "Requested resource was not found");
                            })
                    .onStatus(
                            status -> status.value() == HttpStatus.CONFLICT.value(),
                            (request, response) -> {
                                throw new ResourceUnavailableException(
                                        "Requested resource is currently unavailable");
                            })
                    .body(Boolean.class);

            if (available == null) {
                throw new ResourceUnavailableException(
                        "Resource availability could not be verified");
            }

            return available;
        } catch (ResourceNotFoundException | ResourceUnavailableException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResourceUnavailableException(
                    "Resource availability service is unavailable");
        }
    }

    private String getAuthorizationHeader() {
        if (!(RequestContextHolder.getRequestAttributes()
                instanceof ServletRequestAttributes attributes)) {
            throw new IllegalStateException(
                    "No current HTTP request available");
        }

        HttpServletRequest request = attributes.getRequest();
        String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")) {
            throw new IllegalStateException(
                    "Authorization Bearer token is missing");
        }

        return authorizationHeader;
    }
}