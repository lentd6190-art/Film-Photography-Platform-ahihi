package com.lentd6190art.fpp.community.equipmentreview;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@Transactional
public class EquipmentReviewService {

    private final EquipmentReviewRepository reviewRepository;

    public EquipmentReviewService(EquipmentReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    @Transactional(readOnly = true)
    public Page<EquipmentReviewResponse> getResourceReviews(
            UUID resourceId,
            Pageable pageable) {

        return reviewRepository.findByResourceId(resourceId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<EquipmentReviewResponse> getMyReviews(
            Authentication authentication,
            Pageable pageable) {

        UUID userId = currentUserId(authentication);

        return reviewRepository.findByUserId(userId, pageable)
                .map(this::toResponse);
    }

    public EquipmentReviewResponse createReview(
            EquipmentReviewRequest request,
            Authentication authentication) {

        UUID userId = currentUserId(authentication);

        if (reviewRepository.existsByUserIdAndResourceId(
                userId, request.resourceId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already reviewed this equipment");
        }

        EquipmentReview review = new EquipmentReview();
        review.setUserId(userId);
        review.setResourceId(request.resourceId());
        review.setRating(request.rating());
        review.setComment(normalizeComment(request.comment()));

        try {
            return toResponse(reviewRepository.saveAndFlush(review));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already reviewed this equipment");
        }
    }

    public EquipmentReviewResponse updateReview(
            UUID id,
            EquipmentReviewRequest request,
            Authentication authentication) {

        EquipmentReview review = findReview(id);
        requireOwnerOrAdmin(review, authentication);

        if (!review.getResourceId().equals(request.resourceId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Resource cannot be changed");
        }

        review.setRating(request.rating());
        review.setComment(normalizeComment(request.comment()));

        return toResponse(reviewRepository.save(review));
    }

    public void deleteReview(
            UUID id,
            Authentication authentication) {

        EquipmentReview review = findReview(id);
        requireOwnerOrAdmin(review, authentication);
        reviewRepository.delete(review);
    }

    private EquipmentReview findReview(UUID id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Equipment review not found"));
    }

    private UUID currentUserId(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        try {
            return UUID.fromString(authentication.getPrincipal().toString());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid authenticated user");
        }
    }

    private void requireOwnerOrAdmin(
            EquipmentReview review,
            Authentication authentication) {

        UUID userId = currentUserId(authentication);

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin && !review.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private String normalizeComment(String comment) {
        if (comment == null || comment.isBlank()) {
            return null;
        }

        return comment.trim();
    }

    private EquipmentReviewResponse toResponse(EquipmentReview review) {
        return new EquipmentReviewResponse(
                review.getId(),
                review.getUserId(),
                review.getResourceId(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt());
    }
}