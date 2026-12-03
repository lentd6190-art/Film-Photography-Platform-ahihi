-- Add reservation-level notes without modifying the applied V1 migration.
ALTER TABLE reservations
ADD COLUMN notes TEXT;