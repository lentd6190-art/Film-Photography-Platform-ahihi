package com.lentd6190art.fpp.community.moderation;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ContentModerationAuditService {

    private final ContentModerationLogRepository repository;

    public ContentModerationAuditService(ContentModerationLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(
            ModeratedContentType contentType,
            UUID contentId,
            String previousStatus,
            String newStatus,
            UUID moderatorId,
            String reason) {

        repository.save(new ContentModerationLog(
                contentType,
                contentId,
                previousStatus,
                newStatus,
                moderatorId,
                reason == null || reason.isBlank() ? null : reason.trim()));
    }

    @Transactional(readOnly = true)
    public List<ContentModerationLog> getHistory(
            ModeratedContentType contentType,
            UUID contentId) {

        return repository.findByContentTypeAndContentIdOrderByCreatedAtDesc(
                contentType,
                contentId);
    }
}