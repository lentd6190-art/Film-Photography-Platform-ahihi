package com.lentd6190art.fpp.community.article;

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

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final ContentCategoryRepository categoryRepository;
    private final ContentTagRepository tagRepository;
    private final ContentModerationAuditService auditService;

    public ArticleService(
            ArticleRepository articleRepository,
            ContentCategoryRepository categoryRepository,
            ContentTagRepository tagRepository,
            ContentModerationAuditService auditService) {
        this.articleRepository = articleRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<ArticleResponse> getPublishedArticles(UUID categoryId, Pageable pageable) {
        Page<Article> articles = categoryId == null
                ? articleRepository.findByStatus(ContentStatus.PUBLISHED, pageable)
                : articleRepository.findByStatusAndCategory_Id(
                        ContentStatus.PUBLISHED, categoryId, pageable);

        return articles.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ArticleResponse> getMyArticles(Authentication authentication, Pageable pageable) {
        UUID userId = currentUserId(authentication);
        return articleRepository.findByAuthorId(userId, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ArticleResponse getArticle(UUID id, Authentication authentication) {
        Article article = findArticle(id);

        if (article.getStatus() != ContentStatus.PUBLISHED) {
            requireOwnerOrAdmin(article, authentication);
        }

        return toResponse(article);
    }

    public ArticleResponse createArticle(
            ArticleRequest request,
            Authentication authentication) {
        Article article = new Article();
        article.setAuthorId(currentUserId(authentication));
        applyRequest(article, request);
        article.setStatus(ContentStatus.DRAFT);

        return toResponse(articleRepository.save(article));
    }

    public ArticleResponse updateArticle(
            UUID id,
            ArticleRequest request,
            Authentication authentication) {
        Article article = findArticle(id);
        requireOwnerOrAdmin(article, authentication);

        boolean requiresModeration = article.getStatus() == ContentStatus.PUBLISHED;

        applyRequest(article, request);

        if (requiresModeration) {
            article.setStatus(ContentStatus.DRAFT);
        }

        return toResponse(articleRepository.save(article));
    }

    public ArticleResponse updateStatus(
            UUID id,
            ArticleStatusRequest request,
            Authentication authentication) {
        requireAdmin(authentication);

        Article article = findArticle(id);
        ContentStatus newStatus = request.status();

        if (newStatus != ContentStatus.PUBLISHED
                && newStatus != ContentStatus.HIDDEN
                && newStatus != ContentStatus.REJECTED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "ADMIN can only set status to PUBLISHED, HIDDEN or REJECTED");
        }

        ContentStatus previousStatus = article.getStatus();

        if (previousStatus != newStatus) {
            UUID moderatorId = currentUserId(authentication);

            if (newStatus == ContentStatus.PUBLISHED) {
                article.setPublishedAt(Instant.now());
            }

            article.setStatus(newStatus);
            articleRepository.save(article);

            auditService.record(
                    ModeratedContentType.ARTICLE,
                    article.getId(),
                    previousStatus.name(),
                    newStatus.name(),
                    moderatorId,
                    request.reason());
        }

        return toResponse(article);
    }

    public void deleteArticle(UUID id, Authentication authentication) {
        Article article = findArticle(id);
        requireOwnerOrAdmin(article, authentication);
        articleRepository.delete(article);
    }

    private void applyRequest(Article article, ArticleRequest request) {
        article.setTitle(request.title().trim());
        article.setDescription(request.description());
        article.setContent(request.content());

        if (request.categoryId() == null) {
            article.setCategory(null);
        } else {
            ContentCategory category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Content category not found"));
            article.setCategory(category);
        }

        article.getTags().clear();

        if (request.tagIds() != null && !request.tagIds().isEmpty()) {
            List<ContentTag> tags = tagRepository.findAllById(request.tagIds());

            if (tags.size() != request.tagIds().stream().distinct().count()) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "One or more content tags were not found");
            }

            article.getTags().addAll(tags);
        }

        article.setImages(request.images() == null
                ? new String[0]
                : request.images().toArray(String[]::new));
    }

    private Article findArticle(UUID id) {
        return articleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Article not found"));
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
            Article article,
            Authentication authentication) {
        UUID userId = currentUserId(authentication);

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin && !article.getAuthorId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private ArticleResponse toResponse(Article article) {
        List<ArticleResponse.TagResponse> tags = article.getTags().stream()
                .map(tag -> new ArticleResponse.TagResponse(tag.getId(), tag.getName()))
                .toList();

        return new ArticleResponse(
                article.getId(),
                article.getAuthorId(),
                article.getCategory() == null ? null : article.getCategory().getId(),
                article.getCategory() == null ? null : article.getCategory().getName(),
                article.getTitle(),
                article.getDescription(),
                article.getContent(),
                article.getStatus(),
                article.getPublishedAt(),
                List.of(article.getImages()),
                tags,
                article.getCreatedAt(),
                article.getUpdatedAt());
    }
}