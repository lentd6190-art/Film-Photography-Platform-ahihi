package com.lentd6190art.fpp.community.discussion;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/discussions")
public class DiscussionController {

    private final DiscussionService service;

    public DiscussionController(DiscussionService service) {
        this.service = service;
    }

    @GetMapping
    public Page<DiscussionResponse> getPublished(
            @RequestParam(required = false) UUID categoryId,
            @PageableDefault(size = 10, sort = "createdAt",
                    direction = Sort.Direction.DESC) Pageable pageable) {
        return service.getPublishedDiscussions(categoryId, pageable);
    }

    @GetMapping("/mine")
    public Page<DiscussionResponse> getMine(
            Authentication authentication,
            @PageableDefault(size = 10, sort = "createdAt",
                    direction = Sort.Direction.DESC) Pageable pageable) {
        return service.getMyDiscussions(authentication, pageable);
    }

    @GetMapping("/{id}")
    public DiscussionResponse getById(
            @PathVariable UUID id, Authentication authentication) {
        return service.getDiscussion(id, authentication);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DiscussionResponse create(
            @Valid @RequestBody DiscussionRequest request,
            Authentication authentication) {
        return service.createDiscussion(request, authentication);
    }

    @PutMapping("/{id}")
    public DiscussionResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody DiscussionRequest request,
            Authentication authentication) {
        return service.updateDiscussion(id, request, authentication);
    }

    @PatchMapping("/{id}/status")
    public DiscussionResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody DiscussionStatusRequest request,
            Authentication authentication) {
        return service.updateStatus(id, request, authentication);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID id, Authentication authentication) {
        service.deleteDiscussion(id, authentication);
    }
}