ALTER TABLE app_users
    ADD COLUMN IF NOT EXISTS business_name VARCHAR(180),
    ADD COLUMN IF NOT EXISTS business_address TEXT,
    ADD COLUMN IF NOT EXISTS business_phone VARCHAR(80),
    ADD COLUMN IF NOT EXISTS company_logo_url TEXT;

ALTER TABLE hotel_room_prices
    ADD COLUMN IF NOT EXISTS price_type VARCHAR(40) NOT NULL DEFAULT 'SEASONAL',
    ADD COLUMN IF NOT EXISTS label VARCHAR(120),
    ADD COLUMN IF NOT EXISTS discount_percent NUMERIC(6, 2);

ALTER TABLE tours
    ADD COLUMN IF NOT EXISTS entry_ticket_price NUMERIC(12, 2),
    ADD COLUMN IF NOT EXISTS shared_transfer_price NUMERIC(12, 2),
    ADD COLUMN IF NOT EXISTS private_car_price NUMERIC(12, 2),
    ADD COLUMN IF NOT EXISTS entry_time TIME,
    ADD COLUMN IF NOT EXISTS exit_time TIME;

UPDATE tours
SET entry_ticket_price = COALESCE(entry_ticket_price, adult_price),
    shared_transfer_price = COALESCE(shared_transfer_price, adult_price),
    private_car_price = COALESCE(private_car_price, adult_price)
WHERE entry_ticket_price IS NULL
   OR shared_transfer_price IS NULL
   OR private_car_price IS NULL;

ALTER TABLE tours
    ALTER COLUMN entry_ticket_price SET NOT NULL,
    ALTER COLUMN shared_transfer_price SET NOT NULL,
    ALTER COLUMN private_car_price SET NOT NULL;

ALTER TABLE itinerary_items
    ADD COLUMN IF NOT EXISTS room_count INTEGER,
    ADD COLUMN IF NOT EXISTS passenger_count INTEGER,
    ADD COLUMN IF NOT EXISTS pickup_location VARCHAR(240),
    ADD COLUMN IF NOT EXISTS dropoff_location VARCHAR(240),
    ADD COLUMN IF NOT EXISTS pickup_time TIME,
    ADD COLUMN IF NOT EXISTS service_end_time TIME,
    ADD COLUMN IF NOT EXISTS coupon_code VARCHAR(80),
    ADD COLUMN IF NOT EXISTS discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS discount_coupons (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(80) NOT NULL UNIQUE,
    description TEXT,
    discount_percent NUMERIC(6, 2),
    discount_amount NUMERIC(12, 2),
    valid_from DATE,
    valid_to DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by_user_id BIGINT REFERENCES app_users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
