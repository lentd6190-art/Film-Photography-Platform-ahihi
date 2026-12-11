package com.lentd6190art.fpp.community.equipmentreview;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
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
import static org.mockito.Mockito.doReturn;

class EquipmentReviewServiceTest {

        private EquipmentReviewRepository reviewRepository;
        private EquipmentReviewService reviewService;

        private final UUID ownerId = UUID.randomUUID();
        private final UUID otherUserId = UUID.randomUUID();
        private final UUID adminId = UUID.randomUUID();
        private final UUID resourceId = UUID.randomUUID();
        private final UUID reviewId = UUID.randomUUID();

        @BeforeEach
        void setUp() {
                reviewRepository = mock(EquipmentReviewRepository.class);
                reviewService = new EquipmentReviewService(reviewRepository);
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

                EquipmentReviewRequest request = new EquipmentReviewRequest(resourceId, (short) 5,
                                "  Excellent camera  ");

                EquipmentReviewResponse response = reviewService.createReview(request, authentication);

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

                EquipmentReviewRequest request = new EquipmentReviewRequest(resourceId, (short) 4, "Good");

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

                EquipmentReviewRequest request = new EquipmentReviewRequest(resourceId, (short) 4, "Good");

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

                EquipmentReviewRequest request = new EquipmentReviewRequest(resourceId, (short) 3, "Updated comment");

                EquipmentReviewResponse response = reviewService.updateReview(reviewId, request, authentication);

                assertEquals((short) 3, response.rating());
                assertEquals("Updated comment", response.comment());
                verify(reviewRepository).save(review);
        }

        @Test
        void updateReview_shouldRejectOtherUser() {
                Authentication authentication = authentication(otherUserId);
                EquipmentReview review = existingReview(ownerId);

                when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

                EquipmentReviewRequest request = new EquipmentReviewRequest(resourceId, (short) 3, "Updated");

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> reviewService.updateReview(reviewId, request, authentication));

                assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
                verify(reviewRepository, never()).save(any());
        }

        @Test
        void updateReview_shouldAllowAdmin() {
                Authentication authentication = adminAuthentication(adminId);
                EquipmentReview review = existingReview(ownerId);

                when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));
                when(reviewRepository.save(review)).thenReturn(review);

                EquipmentReviewRequest request = new EquipmentReviewRequest(resourceId, (short) 4, "Admin update");

                EquipmentReviewResponse response = reviewService.updateReview(reviewId, request, authentication);

                assertEquals((short) 4, response.rating());
                verify(reviewRepository).save(review);
        }

        @Test
        void updateReview_shouldRejectChangingResource() {
                Authentication authentication = authentication(ownerId);
                EquipmentReview review = existingReview(ownerId);

                when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

                EquipmentReviewRequest request = new EquipmentReviewRequest(UUID.randomUUID(), (short) 4, "Updated");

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
        void deleteReview_shouldAllowAdmin() {
                Authentication authentication = adminAuthentication(adminId);
                EquipmentReview review = existingReview(ownerId);

                when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

                reviewService.deleteReview(reviewId, authentication);

                verify(reviewRepository).delete(review);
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
                doReturn(List.of()).when(authentication).getAuthorities();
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