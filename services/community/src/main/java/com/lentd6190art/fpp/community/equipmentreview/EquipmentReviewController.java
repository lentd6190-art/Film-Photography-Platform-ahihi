package com.lentd6190art.fpp.community.equipmentreview;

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
@RequestMapping("/api/equipment-reviews")
public class EquipmentReviewController {

    private final EquipmentReviewService reviewService;

    public EquipmentReviewController(EquipmentReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public Page<EquipmentReviewResponse> getResourceReviews(
            @RequestParam UUID resourceId,
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return reviewService.getResourceReviews(resourceId, pageable);
    }

    @GetMapping("/mine")
    public Page<EquipmentReviewResponse> getMyReviews(
            Authentication authentication,
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return reviewService.getMyReviews(authentication, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EquipmentReviewResponse createReview(
            @Valid @RequestBody EquipmentReviewRequest request,
            Authentication authentication) {

        return reviewService.createReview(request, authentication);
    }

    @PutMapping("/{id}")
    public EquipmentReviewResponse updateReview(
            @PathVariable UUID id,
            @Valid @RequestBody EquipmentReviewRequest request,
            Authentication authentication) {

        return reviewService.updateReview(id, request, authentication);
    }

    @PatchMapping("/{id}/moderation")
    public EquipmentReviewResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody EquipmentReviewStatusRequest request,
            Authentication authentication) {

        return reviewService.updateStatus(id, request, authentication);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReview(
            @PathVariable UUID id,
            Authentication authentication) {

        reviewService.deleteReview(id, authentication);
    }
}