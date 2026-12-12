package com.lentd6190art.fpp.community.equipmentreview;

import com.lentd6190art.fpp.community.moderation.ContentModerationAuditService;
import com.lentd6190art.fpp.community.moderation.ModeratedContentType;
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
    private final ContentModerationAuditService auditService;

    public EquipmentReviewService(
            EquipmentReviewRepository reviewRepository,
            ContentModerationAuditService auditService) {
        this.reviewRepository = reviewRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<EquipmentReviewResponse> getResourceReviews(
            UUID resourceId,
            Pageable pageable) {

        return reviewRepository.findByResourceIdAndStatus(
                        resourceId,
                        EquipmentReviewStatus.PUBLISHED,
                        pageable)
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
        requireOwner(review, authentication);

        if (!review.getResourceId().equals(request.resourceId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Resource cannot be changed");
        }

        review.setRating(request.rating());
        review.setComment(normalizeComment(request.comment()));

        // Edited reviews must be approved again before becoming public.
        if (review.getStatus() == EquipmentReviewStatus.PUBLISHED) {
            review.setStatus(EquipmentReviewStatus.DRAFT);
        }

        return toResponse(reviewRepository.save(review));
    }

    public void deleteReview(
            UUID id,
            Authentication authentication) {

        EquipmentReview review = findReview(id);
        requireOwner(review, authentication);
        reviewRepository.delete(review);
    }

    public EquipmentReviewResponse updateStatus(
            UUID id,
            EquipmentReviewStatusRequest request,
            Authentication authentication) {

        UUID moderatorId = currentUserId(authentication);
        requireAdmin(authentication);

        EquipmentReview review = findReview(id);
        EquipmentReviewStatus newStatus = request.status();

        if (newStatus != EquipmentReviewStatus.PUBLISHED
                && newStatus != EquipmentReviewStatus.HIDDEN
                && newStatus != EquipmentReviewStatus.REJECTED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported moderation status");
        }

        EquipmentReviewStatus previousStatus = review.getStatus();

        if (previousStatus != newStatus) {
            review.setStatus(newStatus);

            auditService.record(
                    ModeratedContentType.EQUIPMENT_REVIEW,
                    review.getId(),
                    previousStatus.name(),
                    newStatus.name(),
                    moderatorId,
                    request.reason());
        }

        return toResponse(reviewRepository.save(review));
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

    private void requireOwner(
            EquipmentReview review,
            Authentication authentication) {

        UUID userId = currentUserId(authentication);

        if (!review.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private void requireAdmin(Authentication authentication) {
        boolean isAdmin = authentication != null
                && authentication.getAuthorities() != null
                && authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin) {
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