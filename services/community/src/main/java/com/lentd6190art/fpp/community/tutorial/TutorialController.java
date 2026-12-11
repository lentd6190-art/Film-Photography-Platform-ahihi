package com.lentd6190art.fpp.community.tutorial;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/tutorials")
public class TutorialController {

    private final TutorialService tutorialService;

    public TutorialController(TutorialService tutorialService) {
        this.tutorialService = tutorialService;
    }

    @GetMapping
    public Page<TutorialResponse> getPublishedTutorials(
            @RequestParam(required = false) UUID categoryId,
            @PageableDefault(size = 10, sort = "createdAt",
                    direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return tutorialService.getPublishedTutorials(categoryId, pageable);
    }

    @GetMapping("/mine")
    public Page<TutorialResponse> getMyTutorials(
            Authentication authentication,
            @PageableDefault(size = 10, sort = "createdAt",
                    direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return tutorialService.getMyTutorials(authentication, pageable);
    }

    @GetMapping("/{id}")
    public TutorialResponse getTutorial(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        return tutorialService.getTutorial(id, authentication);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TutorialResponse createTutorial(
            @Valid @RequestBody TutorialRequest request,
            Authentication authentication
    ) {
        return tutorialService.createTutorial(request, authentication);
    }

    @PutMapping("/{id}")
    public TutorialResponse updateTutorial(
            @PathVariable UUID id,
            @Valid @RequestBody TutorialRequest request,
            Authentication authentication
    ) {
        return tutorialService.updateTutorial(id, request, authentication);
    }

    @PatchMapping("/{id}/status")
    public TutorialResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody TutorialStatusRequest request,
            Authentication authentication
    ) {
        return tutorialService.updateStatus(id, request, authentication);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTutorial(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        tutorialService.deleteTutorial(id, authentication);
    }
}