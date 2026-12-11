package com.lentd6190art.fpp.community.discussion;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
public class CommentController {

    private final DiscussionService service;

    public CommentController(DiscussionService service) {
        this.service = service;
    }

    @GetMapping("/api/discussions/{discussionId}/comments")
    public List<CommentResponse> getComments(@PathVariable UUID discussionId) {
        return service.getComments(discussionId);
    }

    @PostMapping("/api/discussions/{discussionId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse create(
            @PathVariable UUID discussionId,
            @Valid @RequestBody CommentRequest request,
            Authentication authentication) {
        return service.createComment(discussionId, request, authentication);
    }

    @PutMapping("/api/comments/{commentId}")
    public CommentResponse update(
            @PathVariable UUID commentId,
            @Valid @RequestBody CommentRequest request,
            Authentication authentication) {
        return service.updateComment(commentId, request, authentication);
    }

    @DeleteMapping("/api/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID commentId, Authentication authentication) {
        service.deleteComment(commentId, authentication);
    }
}