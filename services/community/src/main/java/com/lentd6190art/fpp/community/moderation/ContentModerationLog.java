package com.lentd6190art.fpp.community.moderation;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "content_moderation_logs")
public class ContentModerationLog {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 40)
    private ModeratedContentType contentType;

    @Column(name = "content_id", nullable = false)
    private UUID contentId;

    @Column(name = "previous_status", length = 30)
    private String previousStatus;

    @Column(name = "new_status", nullable = false, length = 30)
    private String newStatus;

    @Column(name = "moderator_id", nullable = false)
    private UUID moderatorId;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ContentModerationLog() {
    }

    public ContentModerationLog(
            ModeratedContentType contentType,
            UUID contentId,
            String previousStatus,
            String newStatus,
            UUID moderatorId,
            String reason) {
        this.contentType = contentType;
        this.contentId = contentId;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.moderatorId = moderatorId;
        this.reason = reason;
    }

    public UUID getId() {
        return id;
    }

    public ModeratedContentType getContentType() {
        return contentType;
    }

    public UUID getContentId() {
        return contentId;
    }

    public String getPreviousStatus() {
        return previousStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public UUID getModeratorId() {
        return moderatorId;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}