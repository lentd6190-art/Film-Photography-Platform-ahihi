-- Add a stable booking reference for QR/reference-based check-in.
ALTER TABLE reservations
    ADD COLUMN booking_reference VARCHAR(32),
    ADD COLUMN service_package_provider_id UUID;

-- Backfill existing reservations before enforcing NOT NULL.
UPDATE reservations
SET booking_reference = UPPER(REPLACE(gen_random_uuid()::TEXT, '-', ''))
WHERE booking_reference IS NULL;

ALTER TABLE reservations
    ALTER COLUMN booking_reference SET NOT NULL;

ALTER TABLE reservations
    ADD CONSTRAINT uq_reservations_booking_reference
        UNIQUE (booking_reference);

-- Extend the existing service_sessions table from V1.
-- session_start is the actual check-in time.
-- session_end remains NULL until checkout.
ALTER TABLE service_sessions
    ALTER COLUMN session_end DROP NOT NULL;

ALTER TABLE service_sessions
    ADD COLUMN provider_id UUID,
    ADD COLUMN actual_duration_minutes INTEGER;

-- One session per reservation.
-- Remove the non-unique index created by V1 because UNIQUE creates its own index.
DROP INDEX IF EXISTS idx_service_sessions_reservation_id;

ALTER TABLE service_sessions
    ADD CONSTRAINT uq_service_sessions_reservation
        UNIQUE (reservation_id);

ALTER TABLE service_sessions
    ADD CONSTRAINT chk_service_sessions_actual_duration
        CHECK (
            actual_duration_minutes IS NULL
            OR actual_duration_minutes >= 0
        );

-- Preserve the resources used during a service session.
CREATE TABLE session_resources (
    id UUID DEFAULT gen_random_uuid() NOT NULL,
    session_id UUID NOT NULL,
    allocation_id UUID NOT NULL,
    resource_id UUID NOT NULL,
    resource_type VARCHAR(30) NOT NULL,
    quantity INTEGER NOT NULL,
    usage_notes TEXT,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,

    CONSTRAINT session_resources_pkey PRIMARY KEY (id),

    CONSTRAINT fk_session_resources_session
        FOREIGN KEY (session_id)
        REFERENCES service_sessions(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_session_resources_allocation
        FOREIGN KEY (allocation_id)
        REFERENCES resource_allocations(id)
        ON DELETE RESTRICT,

    CONSTRAINT uq_session_resources_allocation
        UNIQUE (session_id, allocation_id),

    CONSTRAINT chk_session_resources_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_session_resources_type
        CHECK (
            resource_type IN (
                'CREATIVE_SPACE',
                'EQUIPMENT',
                'CONSUMABLE'
            )
        )
);

CREATE INDEX idx_session_resources_session
    ON session_resources(session_id);

-- Snapshot additional services and their prices at checkout.
CREATE TABLE session_additional_services (
    id UUID DEFAULT gen_random_uuid() NOT NULL,
    session_id UUID NOT NULL,
    service_name VARCHAR(200) NOT NULL,
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL,
    subtotal NUMERIC(12, 2) NOT NULL,
    notes TEXT,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,

    CONSTRAINT session_additional_services_pkey PRIMARY KEY (id),

    CONSTRAINT fk_session_additional_services_session
        FOREIGN KEY (session_id)
        REFERENCES service_sessions(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_session_additional_services_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_session_additional_services_unit_price
        CHECK (unit_price >= 0),

    CONSTRAINT chk_session_additional_services_subtotal
        CHECK (subtotal >= 0)
);

CREATE INDEX idx_session_additional_services_session
    ON session_additional_services(session_id);
