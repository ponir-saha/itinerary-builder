ALTER TABLE itineraries
    ADD COLUMN selected_version_id BIGINT;

ALTER TABLE itineraries
    ADD CONSTRAINT fk_itineraries_selected_version
        FOREIGN KEY (selected_version_id) REFERENCES itinerary_versions(id);
