ALTER TABLE reservations
    ADD COLUMN service_package_id UUID,
    ADD COLUMN service_package_name VARCHAR(200),
    ADD COLUMN service_package_price NUMERIC(12, 2);

ALTER TABLE reservations
    ADD CONSTRAINT chk_reservations_service_package_price
        CHECK (
            service_package_price IS NULL
            OR service_package_price >= 0
        ),
    ADD CONSTRAINT chk_reservations_service_package_snapshot
        CHECK (
            (
                service_package_id IS NULL
                AND service_package_name IS NULL
                AND service_package_price IS NULL
            )
            OR
            (
                service_package_id IS NOT NULL
                AND service_package_name IS NOT NULL
                AND service_package_price IS NOT NULL
            )
        );

ALTER TABLE resource_allocations
    DROP CONSTRAINT chk_allocations_resource_type;

ALTER TABLE resource_allocations
    ADD CONSTRAINT chk_allocations_resource_type
        CHECK (
            resource_type IN (
                'CREATIVE_SPACE',
                'EQUIPMENT',
                'CONSUMABLE'
            )
        );

CREATE INDEX idx_reservations_service_package_id
    ON reservations(service_package_id)
    WHERE service_package_id IS NOT NULL;
