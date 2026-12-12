package com.lentd6190art.fpp.community.tutorial;

import com.lentd6190art.fpp.community.article.ContentCategory;
import com.lentd6190art.fpp.community.article.ContentCategoryRepository;
import com.lentd6190art.fpp.community.article.ContentTag;
import com.lentd6190art.fpp.community.article.ContentTagRepository;
import com.lentd6190art.fpp.community.common.enums.ContentStatus;
import com.lentd6190art.fpp.community.moderation.ContentModerationAuditService;
import com.lentd6190art.fpp.community.moderation.ModeratedContentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class TutorialService {

    private final TutorialRepository tutorialRepository;
    private final ContentCategoryRepository categoryRepository;
    private final ContentTagRepository tagRepository;
    private final ContentModerationAuditService auditService;

    public TutorialService(
            TutorialRepository tutorialRepository,
            ContentCategoryRepository categoryRepository,
            ContentTagRepository tagRepository,
            ContentModerationAuditService auditService) {
        this.tutorialRepository = tutorialRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<TutorialResponse> getPublishedTutorials(
            UUID categoryId,
            Pageable pageable) {
        Page<Tutorial> tutorials = categoryId == null
                ? tutorialRepository.findByStatus(ContentStatus.PUBLISHED, pageable)
                : tutorialRepository.findByStatusAndCategory_Id(
                        ContentStatus.PUBLISHED, categoryId, pageable);

        return tutorials.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<TutorialResponse> getMyTutorials(
            Authentication authentication,
            Pageable pageable) {
        UUID userId = currentUserId(authentication);
        return tutorialRepository.findByAuthorId(userId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public TutorialResponse getTutorial(UUID id, Authentication authentication) {
        Tutorial tutorial = findTutorial(id);

        if (tutorial.getStatus() != ContentStatus.PUBLISHED) {
            requireOwnerOrAdmin(tutorial, authentication);
        }

        return toResponse(tutorial);
    }

    public TutorialResponse createTutorial(
            TutorialRequest request,
            Authentication authentication) {
        Tutorial tutorial = new Tutorial();
        tutorial.setAuthorId(currentUserId(authentication));
        applyRequest(tutorial, request);
        tutorial.setStatus(ContentStatus.DRAFT);

        return toResponse(tutorialRepository.save(tutorial));
    }

    public TutorialResponse updateTutorial(
            UUID id,
            TutorialRequest request,
            Authentication authentication) {
        Tutorial tutorial = findTutorial(id);
        requireOwnerOrAdmin(tutorial, authentication);

        applyRequest(tutorial, request);

        if (tutorial.getStatus() == ContentStatus.PUBLISHED) {
            tutorial.setStatus(ContentStatus.DRAFT);
        }

        return toResponse(tutorialRepository.save(tutorial));
    }

    public TutorialResponse updateStatus(
            UUID id,
            TutorialStatusRequest request,
            Authentication authentication) {
        requireAdmin(authentication);

        Tutorial tutorial = findTutorial(id);
        ContentStatus newStatus = request.status();

        if (newStatus != ContentStatus.PUBLISHED
                && newStatus != ContentStatus.HIDDEN
                && newStatus != ContentStatus.REJECTED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "ADMIN can only set status to PUBLISHED, HIDDEN or REJECTED");
        }

        ContentStatus previousStatus = tutorial.getStatus();

        if (previousStatus != newStatus) {
            UUID moderatorId = currentUserId(authentication);
            tutorial.setStatus(newStatus);
            tutorialRepository.save(tutorial);

            auditService.record(
                    ModeratedContentType.TUTORIAL,
                    tutorial.getId(),
                    previousStatus.name(),
                    newStatus.name(),
                    moderatorId,
                    request.reason());
        }

        return toResponse(tutorial);
    }

    public void deleteTutorial(UUID id, Authentication authentication) {
        Tutorial tutorial = findTutorial(id);
        requireOwnerOrAdmin(tutorial, authentication);
        tutorialRepository.delete(tutorial);
    }

    private void applyRequest(Tutorial tutorial, TutorialRequest request) {
        tutorial.setTitle(request.title().trim());
        tutorial.setDescription(request.description());
        tutorial.setContent(request.content());
        tutorial.setContentType(request.contentType() == null
                ? TutorialContentType.GENERAL
                : request.contentType());

        if (request.categoryId() == null) {
            tutorial.setCategory(null);
        } else {
            ContentCategory category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Content category not found"));
            tutorial.setCategory(category);
        }

        tutorial.getTags().clear();

        if (request.tagIds() != null && !request.tagIds().isEmpty()) {
            List<ContentTag> tags = tagRepository.findAllById(request.tagIds());

            if (tags.size() != request.tagIds().stream().distinct().count()) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "One or more content tags were not found");
            }

            tutorial.getTags().addAll(tags);
        }

        tutorial.setImages(request.images() == null
                ? new String[0]
                : request.images().toArray(String[]::new));
    }

    private Tutorial findTutorial(UUID id) {
        return tutorialRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tutorial not found"));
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

    private void requireAdmin(Authentication authentication) {
        currentUserId(authentication);

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private void requireOwnerOrAdmin(
            Tutorial tutorial,
            Authentication authentication) {
        UUID userId = currentUserId(authentication);

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin && !tutorial.getAuthorId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private TutorialResponse toResponse(Tutorial tutorial) {
        List<TutorialResponse.TagResponse> tags = tutorial.getTags().stream()
                .map(tag -> new TutorialResponse.TagResponse(tag.getId(), tag.getName()))
                .toList();

        return new TutorialResponse(
                tutorial.getId(),
                tutorial.getAuthorId(),
                tutorial.getCategory() == null ? null : tutorial.getCategory().getId(),
                tutorial.getCategory() == null ? null : tutorial.getCategory().getName(),
                tutorial.getTitle(),
                tutorial.getDescription(),
                tutorial.getContent(),
                tutorial.getStatus(),
                tutorial.getContentType(),
                List.of(tutorial.getImages()),
                tags,
                tutorial.getCreatedAt(),
                tutorial.getUpdatedAt());
    }
}