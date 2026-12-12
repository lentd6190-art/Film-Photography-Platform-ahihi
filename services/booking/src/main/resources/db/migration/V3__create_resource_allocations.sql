ALTER TABLE reservation_resources
    ADD CONSTRAINT uq_reservation_resources_allocation_reference
    UNIQUE (id, reservation_id, resource_id, resource_type);

CREATE TABLE resource_allocations (
    id UUID DEFAULT gen_random_uuid() NOT NULL,
    reservation_id UUID NOT NULL,
    reservation_resource_id UUID NOT NULL,
    resource_id UUID NOT NULL,
    resource_type VARCHAR(30) NOT NULL,
    quantity INTEGER NOT NULL,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) DEFAULT 'ACTIVE' NOT NULL,
    allocated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    released_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,

    CONSTRAINT resource_allocations_pkey PRIMARY KEY (id),

    CONSTRAINT fk_allocations_reservation_resource
        FOREIGN KEY (
            reservation_resource_id,
            reservation_id,
            resource_id,
            resource_type
        )
        REFERENCES reservation_resources(
            id,
            reservation_id,
            resource_id,
            resource_type
        )
        ON DELETE RESTRICT,

    CONSTRAINT chk_allocations_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_allocations_time
        CHECK (end_time > start_time),

    CONSTRAINT chk_allocations_resource_type
        CHECK (resource_type IN ('CREATIVE_SPACE', 'EQUIPMENT')),

    CONSTRAINT chk_allocations_status
        CHECK (
            (status = 'ACTIVE' AND released_at IS NULL)
            OR
            (status = 'RELEASED' AND released_at IS NOT NULL)
        )
);

CREATE UNIQUE INDEX uq_resource_allocations_active_reservation_resource
    ON resource_allocations(reservation_resource_id)
    WHERE status = 'ACTIVE';

CREATE INDEX idx_resource_allocations_reservation
    ON resource_allocations(reservation_id);

CREATE INDEX idx_resource_allocations_resource_period
    ON resource_allocations(resource_type, resource_id, start_time, end_time)
    WHERE status = 'ACTIVE';

CREATE INDEX idx_resource_allocations_status
    ON resource_allocations(status);
