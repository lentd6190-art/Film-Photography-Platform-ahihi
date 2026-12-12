-- ============================================================
-- FPP-49: Community moderation, search metadata and knowledge base
-- ============================================================

-- 1. Extend article moderation statuses.
ALTER TABLE articles
    DROP CONSTRAINT IF EXISTS chk_articles_status;

ALTER TABLE articles
    ADD CONSTRAINT chk_articles_status
    CHECK (status IN ('DRAFT', 'PUBLISHED', 'HIDDEN', 'REJECTED', 'ARCHIVED'));

-- 2. Extend tutorial moderation statuses.
ALTER TABLE tutorials
    DROP CONSTRAINT IF EXISTS chk_tutorials_status;

ALTER TABLE tutorials
    ADD CONSTRAINT chk_tutorials_status
    CHECK (status IN ('DRAFT', 'PUBLISHED', 'HIDDEN', 'REJECTED', 'ARCHIVED'));

-- 3. Extend discussion moderation statuses.
ALTER TABLE discussions
    DROP CONSTRAINT IF EXISTS chk_discussions_status;

ALTER TABLE discussions
    ADD CONSTRAINT chk_discussions_status
    CHECK (status IN ('DRAFT', 'PUBLISHED', 'HIDDEN', 'REJECTED'));

-- 4. Add tags to discussions.
CREATE TABLE discussion_tags (
    discussion_id UUID NOT NULL,
    tag_id UUID NOT NULL,
    CONSTRAINT pk_discussion_tags PRIMARY KEY (discussion_id, tag_id),
    CONSTRAINT fk_discussion_tags_discussion
        FOREIGN KEY (discussion_id) REFERENCES discussions(id) ON DELETE CASCADE,
    CONSTRAINT fk_discussion_tags_tag
        FOREIGN KEY (tag_id) REFERENCES content_tags(id) ON DELETE CASCADE
);

CREATE INDEX idx_discussion_tags_tag_id
    ON discussion_tags(tag_id);

-- 5. Add moderation fields to equipment reviews.
ALTER TABLE equipment_reviews
    ADD COLUMN status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;

ALTER TABLE equipment_reviews
    ADD CONSTRAINT chk_equipment_reviews_status
    CHECK (status IN ('DRAFT', 'PUBLISHED', 'HIDDEN', 'REJECTED'));

CREATE INDEX idx_equipment_reviews_status_resource
    ON equipment_reviews(status, resource_id);

-- 6. Add separate moderation and search metadata to workshops.
-- Keep the existing business lifecycle in the status column.
ALTER TABLE workshops
    ADD COLUMN moderation_status VARCHAR(30) NOT NULL DEFAULT 'PUBLISHED',
    ADD COLUMN category_id UUID;

-- Preserve existing workshops as published, require approval for new ones.
ALTER TABLE workshops
    ALTER COLUMN moderation_status SET DEFAULT 'DRAFT';

ALTER TABLE workshops
    ADD CONSTRAINT chk_workshops_moderation_status
    CHECK (moderation_status IN ('DRAFT', 'PUBLISHED', 'HIDDEN', 'REJECTED'));

ALTER TABLE workshops
    ADD CONSTRAINT fk_workshops_category
    FOREIGN KEY (category_id) REFERENCES content_categories(id) ON DELETE SET NULL;

CREATE INDEX idx_workshops_moderation_category
    ON workshops(moderation_status, category_id);

-- 7. Add tags to workshops.
CREATE TABLE workshop_tags (
    workshop_id UUID NOT NULL,
    tag_id UUID NOT NULL,
    CONSTRAINT pk_workshop_tags PRIMARY KEY (workshop_id, tag_id),
    CONSTRAINT fk_workshop_tags_workshop
        FOREIGN KEY (workshop_id) REFERENCES workshops(id) ON DELETE CASCADE,
    CONSTRAINT fk_workshop_tags_tag
        FOREIGN KEY (tag_id) REFERENCES content_tags(id) ON DELETE CASCADE
);

CREATE INDEX idx_workshop_tags_tag_id
    ON workshop_tags(tag_id);

-- 8. Generic moderation audit log.
-- No cross-table FK for content_id because it references multiple content tables.
CREATE TABLE content_moderation_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    content_type VARCHAR(40) NOT NULL,
    content_id UUID NOT NULL,
    previous_status VARCHAR(30),
    new_status VARCHAR(30) NOT NULL,
    moderator_id UUID NOT NULL,
    reason TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_content_moderation_logs_type
        CHECK (content_type IN (
            'ARTICLE',
            'TUTORIAL',
            'DISCUSSION',
            'EQUIPMENT_REVIEW',
            'WORKSHOP'
        ))
);

CREATE INDEX idx_moderation_logs_content
    ON content_moderation_logs(content_type, content_id, created_at DESC);

CREATE INDEX idx_moderation_logs_moderator
    ON content_moderation_logs(moderator_id, created_at DESC);



-- 9. Distinguish general tutorials from darkroom techniques.
ALTER TABLE tutorials
    ADD COLUMN content_type VARCHAR(40) NOT NULL DEFAULT 'GENERAL';

ALTER TABLE tutorials
    ADD CONSTRAINT chk_tutorials_content_type
    CHECK (content_type IN ('GENERAL', 'DARKROOM_TECHNIQUE'));

CREATE INDEX idx_tutorials_content_type_status
    ON tutorials(content_type, status);
