package com.lentd6190art.fpp.community.moderation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContentModerationLogRepository
                extends JpaRepository<ContentModerationLog, UUID> {

        List<ContentModerationLog> findByContentTypeAndContentIdOrderByCreatedAtDesc(
                        ModeratedContentType contentType,
                        UUID contentId);
}