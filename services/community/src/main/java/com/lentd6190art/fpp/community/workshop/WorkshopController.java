package com.lentd6190art.fpp.community.workshop;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.lentd6190art.fpp.community.workshop.WorkshopService.RegistrationResponse;
import com.lentd6190art.fpp.community.workshop.WorkshopService.WorkshopRequest;
import com.lentd6190art.fpp.community.workshop.WorkshopService.WorkshopResponse;
import com.lentd6190art.fpp.community.workshop.WorkshopService.WorkshopStatusRequest;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/workshops")
public class WorkshopController {

    private final WorkshopService service;

    public WorkshopController(WorkshopService service) {
        this.service = service;
    }

    @GetMapping
    public Page<WorkshopResponse> getWorkshops(Pageable pageable) {
        return service.getScheduledWorkshops(pageable);
    }

    @GetMapping("/{id}")
    public WorkshopResponse getWorkshop(
            @PathVariable UUID id,
            Authentication authentication) {
        UUID currentUserId = authentication == null
                ? null
                : userId(authentication);

        boolean admin = authentication != null && isAdmin(authentication);

        return service.getWorkshop(id, currentUserId, admin);
    }

    @GetMapping("/mine")
    public Page<WorkshopResponse> getMyWorkshops(
            Authentication authentication,
            Pageable pageable) {
        return service.getMyWorkshops(userId(authentication), pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PROVIDER', 'ADMIN')")
    public WorkshopResponse createWorkshop(
            Authentication authentication,
            @Valid @RequestBody WorkshopRequest request) {
        return service.createWorkshop(userId(authentication), request);
    }

    @PutMapping("/{id}")
    public WorkshopResponse updateWorkshop(
            @PathVariable UUID id,
            Authentication authentication,
            @RequestBody WorkshopRequest request) {
        return service.updateWorkshop(
                id, userId(authentication), isAdmin(authentication), request);
    }

    @PatchMapping("/{id}/status")
    public WorkshopResponse updateStatus(
            @PathVariable UUID id,
            Authentication authentication,
            @RequestBody WorkshopStatusRequest request) {
        return service.updateStatus(
                id,
                userId(authentication),
                isAdmin(authentication),
                request == null ? null : request.status());
    }

    @PatchMapping("/{id}/moderation")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkshopResponse updateModerationStatus(
            @PathVariable UUID id,
            Authentication authentication,
            @Valid @RequestBody WorkshopModerationStatusRequest request) {
        return service.updateModerationStatus(
                id,
                isAdmin(authentication),
                userId(authentication),
                request);
    }

    @GetMapping("/{id}/registrations")
    public List<RegistrationResponse> getWorkshopRegistrations(
            @PathVariable UUID id,
            Authentication authentication) {
        return service.getWorkshopRegistrations(
                id, userId(authentication), isAdmin(authentication));
    }

    @PostMapping("/{id}/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse register(
            @PathVariable UUID id,
            Authentication authentication) {
        return service.register(id, userId(authentication));
    }

    @DeleteMapping("/{id}/registrations/me")
    public RegistrationResponse cancelRegistration(
            @PathVariable UUID id,
            Authentication authentication) {
        return service.cancelRegistration(id, userId(authentication));
    }

    @GetMapping("/registrations/me")
    public List<RegistrationResponse> getMyRegistrations(
            Authentication authentication) {
        return service.getMyRegistrations(userId(authentication));
    }

    private UUID userId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
}