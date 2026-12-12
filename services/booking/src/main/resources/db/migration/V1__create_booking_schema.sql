
-- Reconstructed from the existing booking_db schema.
-- Preserve the existing tables, constraints, indexes and relationships.

CREATE TABLE reservations (
    id UUID DEFAULT gen_random_uuid() NOT NULL,
    user_id UUID NOT NULL,
    status VARCHAR(30) NOT NULL,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    total_amount NUMERIC(12, 2) DEFAULT 0 NOT NULL,

    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,

    CONSTRAINT reservations_pkey PRIMARY KEY (id),
    CONSTRAINT chk_reservations_amount
        CHECK (total_amount >= 0),
    CONSTRAINT chk_reservations_status
        CHECK (
            status IN (
                'PENDING',
                'CONFIRMED',
                'CANCELLED',
                'COMPLETED',
                'REJECTED'
            )
        ),
    CONSTRAINT chk_reservations_time
        CHECK (end_time > start_time)
);

CREATE TABLE reservation_resources (
    id UUID DEFAULT gen_random_uuid() NOT NULL,
    reservation_id UUID NOT NULL,
    resource_id UUID NOT NULL,
    resource_type VARCHAR(30) NOT NULL,
    quantity INTEGER DEFAULT 1 NOT NULL,
    unit_price NUMERIC(12, 2) DEFAULT 0 NOT NULL,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,

    CONSTRAINT reservation_resources_pkey PRIMARY KEY (id),
    CONSTRAINT chk_reservation_resources_price
        CHECK (unit_price >= 0),
    CONSTRAINT chk_reservation_resources_quantity
        CHECK (quantity > 0),
    CONSTRAINT chk_reservation_resources_type
        CHECK (
            resource_type IN (
                'CREATIVE_SPACE',
                'EQUIPMENT',
                'CONSUMABLE',
                'SERVICE_PACKAGE'
            )
        ),
    CONSTRAINT reservation_resources_reservation_id_fkey
        FOREIGN KEY (reservation_id)
        REFERENCES reservations(id)
        ON DELETE CASCADE
);

CREATE TABLE service_sessions (
    id UUID DEFAULT gen_random_uuid() NOT NULL,
    reservation_id UUID NOT NULL,
    session_start TIMESTAMPTZ NOT NULL,
    session_end TIMESTAMPTZ NOT NULL,
    status VARCHAR(30) DEFAULT 'SCHEDULED' NOT NULL,
    notes TEXT,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,

    CONSTRAINT service_sessions_pkey PRIMARY KEY (id),
    CONSTRAINT chk_service_sessions_status
        CHECK (
            status IN (
                'SCHEDULED',
                'IN_PROGRESS',
                'COMPLETED',
                'CANCELLED'
            )
        ),
    CONSTRAINT chk_service_sessions_time
        CHECK (session_end > session_start),
    CONSTRAINT service_sessions_reservation_id_fkey
        FOREIGN KEY (reservation_id)
        REFERENCES reservations(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_reservations_start_time
    ON reservations(start_time);

CREATE INDEX idx_reservations_status
    ON reservations(status);

CREATE INDEX idx_reservations_user_id
    ON reservations(user_id);

CREATE INDEX idx_reservation_resources_reservation_id
    ON reservation_resources(reservation_id);

CREATE INDEX idx_reservation_resources_resource_id
    ON reservation_resources(resource_id);

CREATE INDEX idx_service_sessions_reservation_id
    ON service_sessions(reservation_id);

CREATE INDEX idx_service_sessions_start
    ON service_sessions(session_start);
