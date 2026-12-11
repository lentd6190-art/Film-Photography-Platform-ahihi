ALTER TABLE equipment_reviews
ADD CONSTRAINT uk_equipment_reviews_user_resource
UNIQUE (user_id, resource_id);