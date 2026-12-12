package com.lentd6190art.fpp.community.article;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/articles")
public class ArticleController {

    private final ArticleService articleService;

    public ArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    @GetMapping
    public Page<ArticleResponse> getPublishedArticles(
            @RequestParam(required = false) UUID categoryId,
            @PageableDefault(size = 10, sort = "createdAt",
                    direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return articleService.getPublishedArticles(categoryId, pageable);
    }

    @GetMapping("/mine")
    public Page<ArticleResponse> getMyArticles(
            Authentication authentication,
            @PageableDefault(size = 10, sort = "createdAt",
                    direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return articleService.getMyArticles(authentication, pageable);
    }

    @GetMapping("/{id}")
    public ArticleResponse getArticle(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        return articleService.getArticle(id, authentication);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ArticleResponse createArticle(
            @Valid @RequestBody ArticleRequest request,
            Authentication authentication
    ) {
        return articleService.createArticle(request, authentication);
    }

    @PutMapping("/{id}")
    public ArticleResponse updateArticle(
            @PathVariable UUID id,
            @Valid @RequestBody ArticleRequest request,
            Authentication authentication
    ) {
        return articleService.updateArticle(id, request, authentication);
    }

    @PatchMapping("/{id}/status")
    public ArticleResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody ArticleStatusRequest request,
            Authentication authentication
    ) {
        return articleService.updateStatus(id, request, authentication);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteArticle(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        articleService.deleteArticle(id, authentication);
    }
}