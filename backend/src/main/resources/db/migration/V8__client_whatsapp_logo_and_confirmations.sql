UPDATE clients SET phone = 'UNKNOWN' WHERE phone IS NULL OR trim(phone) = '';
ALTER TABLE clients ALTER COLUMN phone SET NOT NULL;

ALTER TABLE itinerary_items
    ADD COLUMN final_confirmation_code VARCHAR(160);
