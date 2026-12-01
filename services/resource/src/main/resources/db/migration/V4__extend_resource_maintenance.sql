-- Allow maintenance records to target either equipment or creative spaces.
ALTER TABLE maintenance_records
    ALTER COLUMN equipment_id DROP NOT NULL;

ALTER TABLE maintenance_records
    ADD COLUMN creative_space_id UUID
        REFERENCES creative_spaces(id) ON DELETE CASCADE,
    ADD COLUMN scheduled_end_at TIMESTAMPTZ,
    ADD COLUMN reason TEXT;

-- Every maintenance record must belong to exactly one reusable resource.
ALTER TABLE maintenance_records
    ADD CONSTRAINT ck_maintenance_records_one_resource
    CHECK (
        (equipment_id IS NOT NULL AND creative_space_id IS NULL)
        OR
        (equipment_id IS NULL AND creative_space_id IS NOT NULL)
    );

-- If a scheduled end time is provided, it must be after the start time.
ALTER TABLE maintenance_records
    ADD CONSTRAINT ck_maintenance_records_schedule
    CHECK (
        scheduled_end_at IS NULL
        OR scheduled_end_at > scheduled_at
    );

CREATE INDEX idx_maintenance_creative_space_schedule
    ON maintenance_records (creative_space_id, scheduled_at);
