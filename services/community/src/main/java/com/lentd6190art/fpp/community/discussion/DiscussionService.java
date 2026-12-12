package com.lentd6190art.fpp.community.discussion;

import com.lentd6190art.fpp.community.article.ContentCategory;
import com.lentd6190art.fpp.community.article.ContentCategoryRepository;
import com.lentd6190art.fpp.community.article.ContentTag;
import com.lentd6190art.fpp.community.article.ContentTagRepository;
import com.lentd6190art.fpp.community.moderation.ContentModerationAuditService;
import com.lentd6190art.fpp.community.moderation.ModeratedContentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class DiscussionService {

    private final DiscussionRepository discussionRepository;
    private final CommentRepository commentRepository;
    private final ContentCategoryRepository categoryRepository;
    private final ContentTagRepository tagRepository;
    private final ContentModerationAuditService auditService;

    public DiscussionService(
            DiscussionRepository discussionRepository,
            CommentRepository commentRepository,
            ContentCategoryRepository categoryRepository,
            ContentTagRepository tagRepository,
            ContentModerationAuditService auditService) {
        this.discussionRepository = discussionRepository;
        this.commentRepository = commentRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<DiscussionResponse> getPublishedDiscussions(
            UUID categoryId, Pageable pageable) {
        Page<Discussion> discussions = categoryId == null
                ? discussionRepository.findByStatus(DiscussionStatus.PUBLISHED, pageable)
                : discussionRepository.findByStatusAndCategory_Id(
                        DiscussionStatus.PUBLISHED, categoryId, pageable);

        return discussions.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<DiscussionResponse> getMyDiscussions(
            Authentication authentication, Pageable pageable) {
        UUID userId = currentUserId(authentication);
        return discussionRepository.findByUserId(userId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public DiscussionResponse getDiscussion(
            UUID id, Authentication authentication) {
        Discussion discussion = findDiscussion(id);

        if (discussion.getStatus() != DiscussionStatus.PUBLISHED) {
            requireOwnerOrAdmin(discussion, authentication);
        }

        return toResponse(discussion);
    }

    public DiscussionResponse createDiscussion(
            DiscussionRequest request, Authentication authentication) {
        validateRequest(request);

        Discussion discussion = new Discussion();
        discussion.setUserId(currentUserId(authentication));
        applyRequest(discussion, request);
        discussion.setStatus(DiscussionStatus.DRAFT);

        return toResponse(discussionRepository.save(discussion));
    }

    public DiscussionResponse updateDiscussion(
            UUID id, DiscussionRequest request, Authentication authentication) {
        validateRequest(request);
        Discussion discussion = findDiscussion(id);
        requireOwnerOrAdmin(discussion, authentication);

        boolean wasPublished = discussion.getStatus() == DiscussionStatus.PUBLISHED;
        applyRequest(discussion, request);

        if (wasPublished) {
            discussion.setStatus(DiscussionStatus.DRAFT);
        }

        return toResponse(discussionRepository.save(discussion));
    }

    public DiscussionResponse updateStatus(
            UUID id, DiscussionStatusRequest request, Authentication authentication) {
        Discussion discussion = findDiscussion(id);
        requireAdmin(authentication);

        if (request == null || request.status() == null
                || !Set.of(
                        DiscussionStatus.PUBLISHED,
                        DiscussionStatus.HIDDEN,
                        DiscussionStatus.REJECTED)
                        .contains(request.status())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid moderation status");
        }

        DiscussionStatus previousStatus = discussion.getStatus();
        DiscussionStatus newStatus = request.status();

        if (previousStatus != newStatus) {
            UUID moderatorId = currentUserId(authentication);
            discussion.setStatus(newStatus);

            auditService.record(
                    ModeratedContentType.DISCUSSION,
                    discussion.getId(),
                    previousStatus.name(),
                    newStatus.name(),
                    moderatorId,
                    request.reason());
        }

        return toResponse(discussionRepository.save(discussion));
    }

    public void deleteDiscussion(UUID id, Authentication authentication) {
        Discussion discussion = findDiscussion(id);
        requireOwnerOrAdmin(discussion, authentication);
        discussionRepository.delete(discussion);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getComments(UUID discussionId) {
        Discussion discussion = findDiscussion(discussionId);
        if (discussion.getStatus() != DiscussionStatus.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Discussion not found");
        }

        return commentRepository.findByDiscussion_IdOrderByCreatedAtAsc(discussionId)
                .stream().map(this::toCommentResponse).toList();
    }

    public CommentResponse createComment(
            UUID discussionId, CommentRequest request, Authentication authentication) {
        if (request == null || request.content() == null || request.content().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment content is required");
        }

        Discussion discussion = findDiscussion(discussionId);
        if (discussion.getStatus() != DiscussionStatus.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Discussion not found");
        }

        Comment comment = new Comment();
        comment.setDiscussion(discussion);
        comment.setUserId(currentUserId(authentication));
        comment.setContent(request.content().trim());

        if (request.parentCommentId() != null) {
            Comment parent = commentRepository.findById(request.parentCommentId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Parent comment not found"));

            if (!parent.getDiscussion().getId().equals(discussionId)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Parent comment belongs to another discussion");
            }

            comment.setParentComment(parent);
        }

        return toCommentResponse(commentRepository.save(comment));
    }

    public CommentResponse updateComment(
            UUID commentId, CommentRequest request, Authentication authentication) {
        if (request == null || request.content() == null || request.content().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment content is required");
        }

        Comment comment = findComment(commentId);
        requireCommentOwnerOrAdmin(comment, authentication);
        comment.setContent(request.content().trim());

        return toCommentResponse(commentRepository.save(comment));
    }

    public void deleteComment(UUID commentId, Authentication authentication) {
        Comment comment = findComment(commentId);
        requireCommentOwnerOrAdmin(comment, authentication);
        commentRepository.delete(comment);
    }

    private void validateRequest(DiscussionRequest request) {
        if (request == null
                || request.title() == null
                || request.title().isBlank()
                || request.title().trim().length() > 200
                || request.content() == null
                || request.content().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid discussion data");
        }
    }

    private void applyRequest(Discussion discussion, DiscussionRequest request) {
        discussion.setTitle(request.title().trim());
        discussion.setContent(request.content().trim());

        if (request.categoryId() == null) {
            discussion.setCategory(null);
        } else {
            ContentCategory category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Content category not found"));
            discussion.setCategory(category);
        }

        List<UUID> requestedTagIds = request.tagIds() == null
                ? List.of()
                : request.tagIds().stream().filter(id -> id != null).distinct().toList();

        List<ContentTag> tags = tagRepository.findAllById(requestedTagIds);

        if (tags.size() != requestedTagIds.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "One or more content tags not found");
        }

        discussion.getTags().clear();
        discussion.getTags().addAll(new HashSet<>(tags));
    }

    private Discussion findDiscussion(UUID id) {
        return discussionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Discussion not found"));
    }

    private Comment findComment(UUID id) {
        return commentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Comment not found"));
    }

    private UUID currentUserId(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        try {
            return UUID.fromString(authentication.getPrincipal().toString());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Invalid authenticated user");
        }
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private void requireAdmin(Authentication authentication) {
        if (!isAdmin(authentication)) {
            if (authentication == null || authentication.getPrincipal() == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            }
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private void requireOwnerOrAdmin(
            Discussion discussion, Authentication authentication) {
        UUID userId = currentUserId(authentication);
        if (!isAdmin(authentication) && !discussion.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private void requireCommentOwnerOrAdmin(
            Comment comment, Authentication authentication) {
        UUID userId = currentUserId(authentication);
        if (!isAdmin(authentication) && !comment.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private DiscussionResponse toResponse(Discussion discussion) {
        List<UUID> tagIds = discussion.getTags().stream()
                .map(ContentTag::getId)
                .sorted(Comparator.nullsLast(Comparator.naturalOrder()))
                .toList();

        return new DiscussionResponse(
                discussion.getId(),
                discussion.getUserId(),
                discussion.getCategory() == null ? null : discussion.getCategory().getId(),
                discussion.getCategory() == null ? null : discussion.getCategory().getName(),
                discussion.getTitle(),
                discussion.getContent(),
                discussion.getStatus(),
                discussion.getCreatedAt(),
                discussion.getUpdatedAt(),
                tagIds);
    }

    private CommentResponse toCommentResponse(Comment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getDiscussion().getId(),
                comment.getUserId(),
                comment.getParentComment() == null ? null : comment.getParentComment().getId(),
                comment.getContent(),
                comment.getCreatedAt());
    }
}