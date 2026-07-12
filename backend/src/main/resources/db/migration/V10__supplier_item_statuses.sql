ALTER TABLE itinerary_items
    ADD COLUMN supplier_status VARCHAR(40) NOT NULL DEFAULT 'REQUESTED',
    ADD COLUMN supplier_confirmation_note TEXT,
    ADD COLUMN supplier_updated_at TIMESTAMPTZ;

UPDATE itinerary_items
SET supplier_status = 'CONFIRMED',
    supplier_updated_at = NOW()
WHERE final_confirmation_code IS NOT NULL
  AND btrim(final_confirmation_code) <> '';

CREATE INDEX idx_itinerary_items_supplier_status
    ON itinerary_items(supplier_status);
