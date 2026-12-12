package com.lentd6190art.fpp.community.discussion;

import com.lentd6190art.fpp.community.article.ContentCategoryRepository;
import com.lentd6190art.fpp.community.article.ContentTagRepository;
import com.lentd6190art.fpp.community.moderation.ContentModerationAuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DiscussionServiceTest {

        private DiscussionRepository discussionRepository;
        private CommentRepository commentRepository;
        private ContentCategoryRepository categoryRepository;
        private ContentTagRepository tagRepository;
        private ContentModerationAuditService auditService;
        private DiscussionService service;

        private UUID discussionId;
        private UUID userId;
        private UUID otherUserId;

        @BeforeEach
        void setUp() {
                discussionRepository = mock(DiscussionRepository.class);
                commentRepository = mock(CommentRepository.class);
                categoryRepository = mock(ContentCategoryRepository.class);
                tagRepository = mock(ContentTagRepository.class);
                auditService = mock(ContentModerationAuditService.class);

                service = new DiscussionService(
                                discussionRepository,
                                commentRepository,
                                categoryRepository,
                                tagRepository,
                                auditService);

                discussionId = UUID.randomUUID();
                userId = UUID.randomUUID();
                otherUserId = UUID.randomUUID();
        }

        @Test
        void createDiscussion_shouldCreateDraftForAuthenticatedUser() {
                when(discussionRepository.save(any(Discussion.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                DiscussionRequest request = new DiscussionRequest(
                                "  My discussion  ", "  Discussion content  ", null);

                DiscussionResponse response = service.createDiscussion(
                                request, authentication(userId));

                assertEquals(userId, response.userId());
                assertEquals("My discussion", response.title());
                assertEquals("Discussion content", response.content());
                assertEquals(DiscussionStatus.DRAFT, response.status());
                verify(discussionRepository).save(any(Discussion.class));
        }

        @Test
        void createDiscussion_shouldRejectBlankTitle() {
                DiscussionRequest request = new DiscussionRequest(
                                "   ", "Valid content", null);

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.createDiscussion(request, authentication(userId)));

                assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
                verify(discussionRepository, never()).save(any());
        }

        @Test
        void createDiscussion_shouldRejectUnauthenticatedUser() {
                DiscussionRequest request = new DiscussionRequest(
                                "Valid title", "Valid content", null);

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.createDiscussion(request, null));

                assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
                verify(discussionRepository, never()).save(any());
        }

        @Test
        void updateDiscussion_shouldAllowOwner() {
                Discussion discussion = createDiscussion(DiscussionStatus.DRAFT);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));
                when(discussionRepository.save(discussion)).thenReturn(discussion);

                DiscussionRequest request = new DiscussionRequest(
                                "  Updated title  ", "  Updated content  ", null);

                DiscussionResponse response = service.updateDiscussion(
                                discussionId, request, authentication(userId));

                assertEquals("Updated title", response.title());
                assertEquals("Updated content", response.content());
                verify(discussionRepository).save(discussion);
        }

        @Test
        void updateDiscussion_shouldRejectOtherUser() {
                Discussion discussion = createDiscussion(DiscussionStatus.DRAFT);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.updateDiscussion(
                                                discussionId,
                                                new DiscussionRequest("Updated", "Content", null),
                                                authentication(otherUserId)));

                assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
                verify(discussionRepository, never()).save(any());
        }

        @Test
        void updateDiscussion_shouldAllowAdmin() {
                Discussion discussion = createDiscussion(DiscussionStatus.DRAFT);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));
                when(discussionRepository.save(discussion)).thenReturn(discussion);

                DiscussionResponse response = service.updateDiscussion(
                                discussionId,
                                new DiscussionRequest("Admin update", "Content", null),
                                adminAuthentication());

                assertEquals("Admin update", response.title());
                verify(discussionRepository).save(discussion);
        }

        @Test
        void updateStatus_shouldRejectOwnerPublishingDiscussion() {
                Discussion discussion = createDiscussion(DiscussionStatus.DRAFT);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.updateStatus(
                                                discussionId,
                                                new DiscussionStatusRequest(DiscussionStatus.PUBLISHED),
                                                authentication(userId)));

                assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
                verify(discussionRepository, never()).save(any());
                verify(auditService, never()).record(any(), any(), any(), any(), any(), any());
        }

        @Test
        void updateStatus_shouldRejectOtherUser() {
                Discussion discussion = createDiscussion(DiscussionStatus.DRAFT);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.updateStatus(
                                                discussionId,
                                                new DiscussionStatusRequest(DiscussionStatus.PUBLISHED),
                                                authentication(otherUserId)));

                assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
                verify(discussionRepository, never()).save(any());
        }

        @Test
        void updateStatus_shouldAllowAdmin() {
                Discussion discussion = createDiscussion(DiscussionStatus.DRAFT);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));
                when(discussionRepository.save(discussion)).thenReturn(discussion);

                DiscussionResponse response = service.updateStatus(
                                discussionId,
                                new DiscussionStatusRequest(DiscussionStatus.HIDDEN),
                                adminAuthentication());

                assertEquals(DiscussionStatus.HIDDEN, response.status());
                verify(discussionRepository).save(discussion);
        }

        @Test
        void deleteDiscussion_shouldAllowOwner() {
                Discussion discussion = createDiscussion(DiscussionStatus.DRAFT);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));

                service.deleteDiscussion(discussionId, authentication(userId));

                verify(discussionRepository).delete(discussion);
        }

        @Test
        void deleteDiscussion_shouldRejectOtherUser() {
                Discussion discussion = createDiscussion(DiscussionStatus.DRAFT);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.deleteDiscussion(
                                                discussionId, authentication(otherUserId)));

                assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
                verify(discussionRepository, never()).delete(any());
        }

        @Test
        void deleteDiscussion_shouldAllowAdmin() {
                Discussion discussion = createDiscussion(DiscussionStatus.DRAFT);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));

                service.deleteDiscussion(discussionId, adminAuthentication());

                verify(discussionRepository).delete(discussion);
        }

        @Test
        void getComments_shouldRejectUnpublishedDiscussion() {
                Discussion discussion = createDiscussion(DiscussionStatus.DRAFT);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.getComments(discussionId));

                assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
                verify(commentRepository, never())
                                .findByDiscussion_IdOrderByCreatedAtAsc(any());
        }

        @Test
        void createComment_shouldRejectBlankContent() {
                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.createComment(
                                                discussionId,
                                                new CommentRequest("   ", null),
                                                authentication(userId)));

                assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
                verify(commentRepository, never()).save(any());
        }

        @Test
        void createComment_shouldRejectMissingParentComment() {
                Discussion discussion = createDiscussion(DiscussionStatus.PUBLISHED);
                UUID parentId = UUID.randomUUID();

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));
                when(commentRepository.findById(parentId))
                                .thenReturn(Optional.empty());

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.createComment(
                                                discussionId,
                                                new CommentRequest("Reply", parentId),
                                                authentication(userId)));

                assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
                verify(commentRepository, never()).save(any());
        }

        @Test
        void updateComment_shouldAllowOwner() {
                Discussion discussion = createDiscussion(DiscussionStatus.PUBLISHED);
                Comment comment = createComment(discussion, userId);

                when(commentRepository.findById(any(UUID.class)))
                                .thenReturn(Optional.of(comment));
                when(commentRepository.save(comment)).thenReturn(comment);

                CommentResponse response = service.updateComment(
                                UUID.randomUUID(),
                                new CommentRequest("  Updated comment  ", null),
                                authentication(userId));

                assertEquals("Updated comment", response.content());
                verify(commentRepository).save(comment);
        }

        @Test
        void updateComment_shouldRejectOtherUser() {
                Discussion discussion = createDiscussion(DiscussionStatus.PUBLISHED);
                Comment comment = createComment(discussion, userId);

                when(commentRepository.findById(any(UUID.class)))
                                .thenReturn(Optional.of(comment));

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.updateComment(
                                                UUID.randomUUID(),
                                                new CommentRequest("Updated comment", null),
                                                authentication(otherUserId)));

                assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
                verify(commentRepository, never()).save(any());
        }

        @Test
        void updateComment_shouldAllowAdmin() {
                Discussion discussion = createDiscussion(DiscussionStatus.PUBLISHED);
                Comment comment = createComment(discussion, userId);

                when(commentRepository.findById(any(UUID.class)))
                                .thenReturn(Optional.of(comment));
                when(commentRepository.save(comment)).thenReturn(comment);

                CommentResponse response = service.updateComment(
                                UUID.randomUUID(),
                                new CommentRequest("Admin update", null),
                                adminAuthentication());

                assertEquals("Admin update", response.content());
                verify(commentRepository).save(comment);
        }

        @Test
        void deleteComment_shouldAllowOwner() {
                Discussion discussion = createDiscussion(DiscussionStatus.PUBLISHED);
                Comment comment = createComment(discussion, userId);

                when(commentRepository.findById(any(UUID.class)))
                                .thenReturn(Optional.of(comment));

                service.deleteComment(UUID.randomUUID(), authentication(userId));

                verify(commentRepository).delete(comment);
        }

        @Test
        void deleteComment_shouldRejectOtherUser() {
                Discussion discussion = createDiscussion(DiscussionStatus.PUBLISHED);
                Comment comment = createComment(discussion, userId);

                when(commentRepository.findById(any(UUID.class)))
                                .thenReturn(Optional.of(comment));

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.deleteComment(
                                                UUID.randomUUID(), authentication(otherUserId)));

                assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
                verify(commentRepository, never()).delete(any());
        }

        @Test
        void deleteComment_shouldAllowAdmin() {
                Discussion discussion = createDiscussion(DiscussionStatus.PUBLISHED);
                Comment comment = createComment(discussion, userId);

                when(commentRepository.findById(any(UUID.class)))
                                .thenReturn(Optional.of(comment));

                service.deleteComment(UUID.randomUUID(), adminAuthentication());

                verify(commentRepository).delete(comment);
        }

        private Comment createComment(Discussion discussion, UUID ownerId) {
                Comment comment = new Comment();
                comment.setDiscussion(discussion);
                comment.setUserId(ownerId);
                comment.setContent("Original comment");
                return comment;
        }

        private Authentication adminAuthentication() {
                Authentication authentication = mock(Authentication.class);
                when(authentication.getPrincipal()).thenReturn(UUID.randomUUID().toString());
                doReturn(List.of(
                                new org.springframework.security.core.authority.SimpleGrantedAuthority(
                                                "ROLE_ADMIN")))
                                .when(authentication).getAuthorities();
                return authentication;
        }

        @Test
        void getDiscussion_shouldAllowAnonymousToViewPublishedDiscussion() {
                Discussion discussion = createDiscussion(DiscussionStatus.PUBLISHED);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));

                DiscussionResponse response = service.getDiscussion(discussionId, null);

                assertEquals(discussionId, response.id());
                assertEquals(DiscussionStatus.PUBLISHED, response.status());
        }

        @Test
        void getDiscussion_shouldRejectOtherUserFromViewingDraft() {
                Discussion discussion = createDiscussion(DiscussionStatus.DRAFT);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.getDiscussion(
                                                discussionId, authentication(otherUserId)));

                assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        }

        @Test
        void getDiscussion_shouldAllowOwnerToViewDraft() {
                Discussion discussion = createDiscussion(DiscussionStatus.DRAFT);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));

                DiscussionResponse response = service.getDiscussion(
                                discussionId, authentication(userId));

                assertEquals(discussionId, response.id());
                assertEquals(DiscussionStatus.DRAFT, response.status());
        }

        @Test
        void createComment_shouldRejectParentFromAnotherDiscussion() {
                Discussion discussion = createDiscussion(DiscussionStatus.PUBLISHED);
                Discussion anotherDiscussion = createDiscussion(DiscussionStatus.PUBLISHED);
                UUID anotherDiscussionId = UUID.randomUUID();
                ReflectionTestUtils.setField(
                                anotherDiscussion, "id", anotherDiscussionId);

                Comment parent = new Comment();
                parent.setDiscussion(anotherDiscussion);

                UUID parentId = UUID.randomUUID();
                ReflectionTestUtils.setField(parent, "id", parentId);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));
                when(commentRepository.findById(parentId))
                                .thenReturn(Optional.of(parent));

                CommentRequest request = new CommentRequest(
                                "This is a reply", parentId);

                ResponseStatusException exception = assertThrows(
                                ResponseStatusException.class,
                                () -> service.createComment(
                                                discussionId, request, authentication(userId)));

                assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
                verify(commentRepository, never()).save(any(Comment.class));
        }

        @Test
        void createComment_shouldCreateReplyWithinSameDiscussion() {
                Discussion discussion = createDiscussion(DiscussionStatus.PUBLISHED);

                Comment parent = new Comment();
                parent.setDiscussion(discussion);
                parent.setUserId(otherUserId);
                parent.setContent("Parent comment");

                UUID parentId = UUID.randomUUID();
                ReflectionTestUtils.setField(parent, "id", parentId);

                when(discussionRepository.findById(discussionId))
                                .thenReturn(Optional.of(discussion));
                when(commentRepository.findById(parentId))
                                .thenReturn(Optional.of(parent));
                when(commentRepository.save(any(Comment.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                CommentRequest request = new CommentRequest(
                                "  Valid reply  ", parentId);

                CommentResponse response = service.createComment(
                                discussionId, request, authentication(userId));

                assertEquals(discussionId, response.discussionId());
                assertEquals(userId, response.userId());
                assertEquals(parentId, response.parentCommentId());
                assertEquals("Valid reply", response.content());

                verify(commentRepository).save(any(Comment.class));
        }

        private Discussion createDiscussion(DiscussionStatus status) {
                Discussion discussion = new Discussion();

                ReflectionTestUtils.setField(discussion, "id", discussionId);
                discussion.setUserId(userId);
                discussion.setTitle("Film photography discussion");
                discussion.setContent("Discussion content");
                discussion.setStatus(status);

                return discussion;
        }

        private Authentication authentication(UUID id) {
                Authentication authentication = mock(Authentication.class);

                when(authentication.getPrincipal()).thenReturn(id.toString());
                when(authentication.getAuthorities()).thenReturn(List.of());

                return authentication;
        }
}