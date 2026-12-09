ALTER TABLE equipment
    ADD COLUMN total_quantity INTEGER NOT NULL DEFAULT 1;

ALTER TABLE equipment
    ADD CONSTRAINT chk_equipment_total_quantity_positive
    CHECK (total_quantity > 0);
