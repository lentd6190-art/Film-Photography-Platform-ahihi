
package com.lentd6190art.fpp.booking.reservation;

import com.lentd6190art.fpp.booking.exception.ResourceNotFoundException;
import com.lentd6190art.fpp.booking.exception.ResourceUnavailableException;
import com.lentd6190art.fpp.booking.reservation.dto.BookingCatalogResponse;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class BookingCatalogClient {

    private final RestClient restClient;

    public BookingCatalogClient(
            RestClient.Builder restClientBuilder,
            @Value("${app.resource-service.base-url}") String baseUrl) {

        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .build();
    }

    public BookingCatalogResponse getResource(
            ResourceType resourceType,
            UUID resourceId) {

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        if (attributes == null) {
            throw new IllegalStateException(
                    "No current HTTP request available");
        }

        HttpServletRequest currentRequest = attributes.getRequest();

        String authorizationHeader = currentRequest.getHeader(HttpHeaders.AUTHORIZATION);

        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")) {
            throw new IllegalStateException(
                    "Authorization Bearer token is missing");
        }

        return restClient.get()
                .uri(
                        "/api/booking-catalog/{resourceType}/{resourceId}",
                        resourceType.name(),
                        resourceId)
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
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
}
