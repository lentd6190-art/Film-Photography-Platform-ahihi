package com.lentd6190art.fpp.community.article;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ContentMetadataService {

    private final ContentCategoryRepository categoryRepository;
    private final ContentTagRepository tagRepository;

    public ContentMetadataService(
            ContentCategoryRepository categoryRepository,
            ContentTagRepository tagRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
    }

    public List<CategoryResponse> getCategories() {
        return categoryRepository.findAll(Sort.by(Sort.Direction.ASC, "name"))
                .stream()
                .map(this::toCategoryResponse)
                .toList();
    }

    public List<TagResponse> getTags() {
        return tagRepository.findAll(Sort.by(Sort.Direction.ASC, "name"))
                .stream()
                .map(this::toTagResponse)
                .toList();
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String name = normalize(request.name());

        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Category name already exists"
            );
        }

        ContentCategory category = new ContentCategory();
        category.setName(name);
        category.setDescription(request.description());

        return toCategoryResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategory(UUID id, CategoryRequest request) {
        ContentCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Category not found"
                ));

        String name = normalize(request.name());

        categoryRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT, "Category name already exists"
                    );
                });

        category.setName(name);
        category.setDescription(request.description());

        return toCategoryResponse(categoryRepository.save(category));
    }

    @Transactional
    public TagResponse createTag(TagRequest request) {
        String name = normalize(request.name());

        if (tagRepository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Tag name already exists"
            );
        }

        ContentTag tag = new ContentTag();
        tag.setName(name);

        return toTagResponse(tagRepository.save(tag));
    }

    @Transactional
    public TagResponse updateTag(UUID id, TagRequest request) {
        ContentTag tag = tagRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tag not found"
                ));

        String name = normalize(request.name());

        tagRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT, "Tag name already exists"
                    );
                });

        tag.setName(name);

        return toTagResponse(tagRepository.save(tag));
    }

    private String normalize(String name) {
        return name.trim();
    }

    private CategoryResponse toCategoryResponse(ContentCategory category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.getCreatedAt()
        );
    }

    private TagResponse toTagResponse(ContentTag tag) {
        return new TagResponse(tag.getId(), tag.getName());
    }

    public record CategoryRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 2000) String description
    ) {}

    public record TagRequest(
            @NotBlank @Size(max = 80) String name
    ) {}

    public record CategoryResponse(
            UUID id,
            String name,
            String description,
            Instant createdAt
    ) {}

    public record TagResponse(
            UUID id,
            String name
    ) {}
}