ALTER TABLE service_packages
    ADD COLUMN package_type VARCHAR(50) NOT NULL DEFAULT 'PORTRAIT_PHOTOGRAPHY',
    ADD COLUMN capacity INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN supporting_services JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN images JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN terms_and_policies TEXT;

ALTER TABLE service_packages
    ADD CONSTRAINT ck_service_packages_type
        CHECK (package_type IN (
            'PORTRAIT_PHOTOGRAPHY',
            'PRODUCT_PHOTOGRAPHY',
            'FILM_DEVELOPING',
            'DARKROOM_PRINTING',
            'PHOTOGRAPHY_WORKSHOPS'
        )),
    ADD CONSTRAINT ck_service_packages_capacity
        CHECK (capacity >= 0),
    ADD CONSTRAINT ck_service_packages_supporting_services_array
        CHECK (jsonb_typeof(supporting_services) = 'array'),
    ADD CONSTRAINT ck_service_packages_images_array
        CHECK (jsonb_typeof(images) = 'array');
