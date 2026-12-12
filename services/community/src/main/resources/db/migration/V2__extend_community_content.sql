-- Extend knowledge content
ALTER TABLE articles
    ADD COLUMN IF NOT EXISTS description TEXT,
    ADD COLUMN IF NOT EXISTS images TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[];

ALTER TABLE tutorials
    ADD COLUMN IF NOT EXISTS description TEXT,
    ADD COLUMN IF NOT EXISTS category_id UUID,
    ADD COLUMN IF NOT EXISTS images TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[];

-- Extend workshop information
ALTER TABLE workshops
    ADD COLUMN IF NOT EXISTS instructor VARCHAR(200),
    ADD COLUMN IF NOT EXISTS location VARCHAR(250),
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;

UPDATE workshops
SET updated_at = created_at
WHERE updated_at IS NULL;

ALTER TABLE workshops
    ALTER COLUMN updated_at SET DEFAULT CURRENT_TIMESTAMP,
    ALTER COLUMN updated_at SET NOT NULL;

-- Categorize discussions
ALTER TABLE discussions
    ADD COLUMN IF NOT EXISTS category_id UUID;

-- Add category relationships without cross-service dependencies
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'fk_tutorials_category'
          AND conrelid = 'tutorials'::regclass
    ) THEN
        ALTER TABLE tutorials
            ADD CONSTRAINT fk_tutorials_category
            FOREIGN KEY (category_id)
            REFERENCES content_categories(id)
            ON DELETE SET NULL;
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'fk_discussions_category'
          AND conrelid = 'discussions'::regclass
    ) THEN
        ALTER TABLE discussions
            ADD CONSTRAINT fk_discussions_category
            FOREIGN KEY (category_id)
            REFERENCES content_categories(id)
            ON DELETE SET NULL;
    END IF;
END $$;