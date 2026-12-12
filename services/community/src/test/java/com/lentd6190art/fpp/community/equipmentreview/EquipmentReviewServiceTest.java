package com.lentd6190art.fpp.community.equipmentreview;

import com.lentd6190art.fpp.community.moderation.ContentModerationAuditService;
import com.lentd6190art.fpp.community.moderation.ModeratedContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EquipmentReviewServiceTest {

    private EquipmentReviewRepository reviewRepository;
    private ContentModerationAuditService auditService;
    private EquipmentReviewService reviewService;

    private final UUID ownerId = UUID.randomUUID();
    private final UUID otherUserId = UUID.randomUUID();
    private final UUID adminId = UUID.randomUUID();
    private final UUID resourceId = UUID.randomUUID();
    private final UUID reviewId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        reviewRepository = mock(EquipmentReviewRepository.class);
        auditService = mock(ContentModerationAuditService.class);
        reviewService = new EquipmentReviewService(reviewRepository, auditService);
    }

    @Test
    void getResourceReviews_shouldReturnOnlyPublishedReviews() {
        EquipmentReview review = existingReview(ownerId);
        review.setStatus(EquipmentReviewStatus.PUBLISHED);

        when(reviewRepository.findByResourceIdAndStatus(
                resourceId,
                EquipmentReviewStatus.PUBLISHED,
                PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(review)));

        var result = reviewService.getResourceReviews(
                resourceId,
                PageRequest.of(0, 10));

        assertEquals(1, result.getTotalElements());
        verify(reviewRepository).findByResourceIdAndStatus(
                resourceId,
                EquipmentReviewStatus.PUBLISHED,
                PageRequest.of(0, 10));
        verify(reviewRepository, never()).findByResourceId(any(), any());
    }

    @Test
    void createReview_shouldSaveReviewForAuthenticatedUser() {
        Authentication authentication = authentication(ownerId);

        when(reviewRepository.existsByUserIdAndResourceId(ownerId, resourceId))
                .thenReturn(false);

        when(reviewRepository.saveAndFlush(any(EquipmentReview.class)))
                .thenAnswer(invocation -> {
                    EquipmentReview review = invocation.getArgument(0);
                    ReflectionTestUtils.setField(review, "id", reviewId);
                    return review;
                });

        EquipmentReviewRequest request = new EquipmentReviewRequest(
                resourceId, (short) 5, "  Excellent camera  ");

        EquipmentReviewResponse response = reviewService.createReview(
                request, authentication);

        assertEquals(reviewId, response.id());
        assertEquals(ownerId, response.userId());
        assertEquals(resourceId, response.resourceId());
        assertEquals((short) 5, response.rating());
        assertEquals("Excellent camera", response.comment());

        verify(reviewRepository).saveAndFlush(any(EquipmentReview.class));
    }

    @Test
    void createReview_shouldRejectDuplicateReview() {
        Authentication authentication = authentication(ownerId);

        when(reviewRepository.existsByUserIdAndResourceId(ownerId, resourceId))
                .thenReturn(true);

        EquipmentReviewRequest request = new EquipmentReviewRequest(
                resourceId, (short) 4, "Good");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reviewService.createReview(request, authentication));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(reviewRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReview_shouldHandleConcurrentDuplicateConstraintViolation() {
        Authentication authentication = authentication(ownerId);

        when(reviewRepository.existsByUserIdAndResourceId(ownerId, resourceId))
                .thenReturn(false);

        when(reviewRepository.saveAndFlush(any(EquipmentReview.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate review"));

        EquipmentReviewRequest request = new EquipmentReviewRequest(
                resourceId, (short) 4, "Good");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reviewService.createReview(request, authentication));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void updateReview_shouldAllowOwner() {
        Authentication authentication = authentication(ownerId);
        EquipmentReview review = existingReview(ownerId);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));
        when(reviewRepository.save(review)).thenReturn(review);

        EquipmentReviewRequest request = new EquipmentReviewRequest(
                resourceId, (short) 3, "Updated comment");

        EquipmentReviewResponse response = reviewService.updateReview(
                reviewId, request, authentication);

        assertEquals((short) 3, response.rating());
        assertEquals("Updated comment", response.comment());
        verify(reviewRepository).save(review);
    }

    @Test
    void updateReview_shouldResetPublishedReviewToDraft() {
        Authentication authentication = authentication(ownerId);
        EquipmentReview review = existingReview(ownerId);
        review.setStatus(EquipmentReviewStatus.PUBLISHED);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));
        when(reviewRepository.save(review)).thenReturn(review);

        EquipmentReviewRequest request = new EquipmentReviewRequest(
                resourceId, (short) 4, "Edited after publication");

        reviewService.updateReview(reviewId, request, authentication);

        assertEquals(EquipmentReviewStatus.DRAFT, review.getStatus());
        verify(reviewRepository).save(review);
    }

    @Test
    void updateReview_shouldRejectOtherUser() {
        Authentication authentication = authentication(otherUserId);
        EquipmentReview review = existingReview(ownerId);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        EquipmentReviewRequest request = new EquipmentReviewRequest(
                resourceId, (short) 3, "Updated");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reviewService.updateReview(reviewId, request, authentication));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void updateReview_shouldRejectAdminEditingAnotherUsersReview() {
        Authentication authentication = adminAuthentication(adminId);
        EquipmentReview review = existingReview(ownerId);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        EquipmentReviewRequest request = new EquipmentReviewRequest(
                resourceId, (short) 4, "Admin update");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reviewService.updateReview(reviewId, request, authentication));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void updateReview_shouldRejectChangingResource() {
        Authentication authentication = authentication(ownerId);
        EquipmentReview review = existingReview(ownerId);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        EquipmentReviewRequest request = new EquipmentReviewRequest(
                UUID.randomUUID(), (short) 4, "Updated");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reviewService.updateReview(reviewId, request, authentication));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void deleteReview_shouldAllowOwner() {
        Authentication authentication = authentication(ownerId);
        EquipmentReview review = existingReview(ownerId);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        reviewService.deleteReview(reviewId, authentication);

        verify(reviewRepository).delete(review);
    }

    @Test
    void deleteReview_shouldRejectOtherUser() {
        Authentication authentication = authentication(otherUserId);
        EquipmentReview review = existingReview(ownerId);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reviewService.deleteReview(reviewId, authentication));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(reviewRepository, never()).delete(any());
    }

    @Test
    void deleteReview_shouldRejectAdminDeletingAnotherUsersReview() {
        Authentication authentication = adminAuthentication(adminId);
        EquipmentReview review = existingReview(ownerId);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reviewService.deleteReview(reviewId, authentication));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(reviewRepository, never()).delete(any());
    }

    @Test
    void updateStatus_shouldAllowAdminAndRecordAudit() {
        Authentication authentication = adminAuthentication(adminId);
        EquipmentReview review = existingReview(ownerId);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));
        when(reviewRepository.save(review)).thenReturn(review);

        EquipmentReviewStatusRequest request = new EquipmentReviewStatusRequest(
                EquipmentReviewStatus.PUBLISHED, "Approved");

        EquipmentReviewResponse response = reviewService.updateStatus(
                reviewId, request, authentication);

        assertEquals(reviewId, response.id());
        assertEquals(EquipmentReviewStatus.PUBLISHED, review.getStatus());

        verify(auditService).record(
                ModeratedContentType.EQUIPMENT_REVIEW,
                reviewId,
                EquipmentReviewStatus.DRAFT.name(),
                EquipmentReviewStatus.PUBLISHED.name(),
                adminId,
                "Approved");
        verify(reviewRepository).save(review);
    }

    @Test
    void updateStatus_shouldRejectNonAdmin() {
        Authentication authentication = authentication(ownerId);
        EquipmentReview review = existingReview(ownerId);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        EquipmentReviewStatusRequest request = new EquipmentReviewStatusRequest(
                EquipmentReviewStatus.PUBLISHED, "Approve");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reviewService.updateStatus(reviewId, request, authentication));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(reviewRepository, never()).save(any());
        verifyNoInteractions(auditService);
    }

    @Test
    void updateStatus_shouldRejectDraftAsModerationTarget() {
        Authentication authentication = adminAuthentication(adminId);
        EquipmentReview review = existingReview(ownerId);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        EquipmentReviewStatusRequest request = new EquipmentReviewStatusRequest(
                EquipmentReviewStatus.DRAFT, null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reviewService.updateStatus(reviewId, request, authentication));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(reviewRepository, never()).save(any());
        verifyNoInteractions(auditService);
    }

    @Test
    void updateStatus_shouldNotRecordAuditWhenStatusDoesNotChange() {
        Authentication authentication = adminAuthentication(adminId);
        EquipmentReview review = existingReview(ownerId);
        review.setStatus(EquipmentReviewStatus.PUBLISHED);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));
        when(reviewRepository.save(review)).thenReturn(review);

        EquipmentReviewStatusRequest request = new EquipmentReviewStatusRequest(
                EquipmentReviewStatus.PUBLISHED, "Already approved");

        reviewService.updateStatus(reviewId, request, authentication);

        verify(auditService, never()).record(
                any(), any(), any(), any(), any(), any());
        verify(reviewRepository).save(review);
    }

    private EquipmentReview existingReview(UUID userId) {
        EquipmentReview review = new EquipmentReview();
        ReflectionTestUtils.setField(review, "id", reviewId);
        review.setUserId(userId);
        review.setResourceId(resourceId);
        review.setRating((short) 5);
        review.setComment("Original comment");
        return review;
    }

    private Authentication authentication(UUID userId) {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(userId.toString());
        when(authentication.getAuthorities()).thenReturn(List.of());
        return authentication;
    }

    private Authentication adminAuthentication(UUID userId) {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(userId.toString());
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .when(authentication).getAuthorities();
        return authentication;
    }
}