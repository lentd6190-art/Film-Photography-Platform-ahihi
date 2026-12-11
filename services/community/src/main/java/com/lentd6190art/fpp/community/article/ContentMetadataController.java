package com.lentd6190art.fpp.community.article;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

import static com.lentd6190art.fpp.community.article.ContentMetadataService.*;

@RestController
@RequestMapping("/api/content")
public class ContentMetadataController {

    private final ContentMetadataService service;

    public ContentMetadataController(ContentMetadataService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public List<CategoryResponse> getCategories() {
        return service.getCategories();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryResponse createCategory(
            @Valid @RequestBody CategoryRequest request
    ) {
        return service.createCategory(request);
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryResponse updateCategory(
            @PathVariable UUID id,
            @Valid @RequestBody CategoryRequest request
    ) {
        return service.updateCategory(id, request);
    }

    @GetMapping("/tags")
    public List<TagResponse> getTags() {
        return service.getTags();
    }

    @PostMapping("/tags")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public TagResponse createTag(@Valid @RequestBody TagRequest request) {
        return service.createTag(request);
    }

    @PutMapping("/tags/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TagResponse updateTag(
            @PathVariable UUID id,
            @Valid @RequestBody TagRequest request
    ) {
        return service.updateTag(id, request);
    }
}