CREATE TABLE app_users (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(160) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(40) NOT NULL,
    agent_margin_percent NUMERIC(6, 2),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES app_users(id),
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE countries (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    iso_code VARCHAR(3),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE cities (
    id BIGSERIAL PRIMARY KEY,
    country_id BIGINT NOT NULL REFERENCES countries(id),
    name VARCHAR(120) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_city_country_name UNIQUE (country_id, name)
);

CREATE TABLE hotels (
    id BIGSERIAL PRIMARY KEY,
    city_id BIGINT NOT NULL REFERENCES cities(id),
    name VARCHAR(180) NOT NULL,
    location VARCHAR(180),
    address TEXT,
    breakfast_included BOOLEAN NOT NULL DEFAULT FALSE,
    child_policy TEXT,
    extra_bed_policy TEXT,
    cancellation_policy TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE hotel_rooms (
    id BIGSERIAL PRIMARY KEY,
    hotel_id BIGINT NOT NULL REFERENCES hotels(id) ON DELETE CASCADE,
    room_type VARCHAR(140) NOT NULL,
    max_persons INTEGER NOT NULL,
    max_children INTEGER NOT NULL DEFAULT 0,
    extra_bed_available BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE hotel_room_prices (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL REFERENCES hotel_rooms(id) ON DELETE CASCADE,
    currency VARCHAR(3) NOT NULL,
    price_per_night NUMERIC(12, 2) NOT NULL,
    valid_from DATE,
    valid_to DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE tours (
    id BIGSERIAL PRIMARY KEY,
    city_id BIGINT NOT NULL REFERENCES cities(id),
    name VARCHAR(180) NOT NULL,
    description TEXT,
    currency VARCHAR(3) NOT NULL,
    adult_price NUMERIC(12, 2) NOT NULL,
    child_price NUMERIC(12, 2) NOT NULL,
    cancellation_policy TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE transports (
    id BIGSERIAL PRIMARY KEY,
    city_id BIGINT NOT NULL REFERENCES cities(id),
    route_name VARCHAR(180) NOT NULL,
    from_location VARCHAR(180) NOT NULL,
    to_location VARCHAR(180) NOT NULL,
    vehicle_type VARCHAR(120) NOT NULL,
    passenger_capacity INTEGER NOT NULL,
    luggage_capacity INTEGER NOT NULL,
    duration_option VARCHAR(80),
    currency VARCHAR(3) NOT NULL,
    price NUMERIC(12, 2) NOT NULL,
    cancellation_policy TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE clients (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(160) NOT NULL,
    phone VARCHAR(80),
    passport_number VARCHAR(80),
    email VARCHAR(180),
    created_by_agent_id BIGINT REFERENCES app_users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE itineraries (
    id BIGSERIAL PRIMARY KEY,
    client_id BIGINT NOT NULL REFERENCES clients(id),
    agent_id BIGINT NOT NULL REFERENCES app_users(id),
    title VARCHAR(180) NOT NULL,
    status VARCHAR(40) NOT NULL,
    travel_start_date DATE,
    travel_end_date DATE,
    quote_currency VARCHAR(3) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE itinerary_versions (
    id BIGSERIAL PRIMARY KEY,
    itinerary_id BIGINT NOT NULL REFERENCES itineraries(id) ON DELETE CASCADE,
    version_number INTEGER NOT NULL,
    notes TEXT,
    agent_margin_percent NUMERIC(6, 2) NOT NULL,
    exchange_rate_to_quote NUMERIC(14, 6) NOT NULL,
    supplier_total NUMERIC(12, 2) NOT NULL,
    selling_total NUMERIC(12, 2) NOT NULL,
    created_by_user_id BIGINT NOT NULL REFERENCES app_users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_itinerary_version UNIQUE (itinerary_id, version_number)
);

CREATE TABLE itinerary_items (
    id BIGSERIAL PRIMARY KEY,
    version_id BIGINT NOT NULL REFERENCES itinerary_versions(id) ON DELETE CASCADE,
    item_type VARCHAR(40) NOT NULL,
    catalog_item_id BIGINT,
    service_date DATE,
    city_name VARCHAR(120),
    description TEXT NOT NULL,
    quantity INTEGER NOT NULL,
    supplier_currency VARCHAR(3) NOT NULL,
    supplier_unit_price NUMERIC(12, 2) NOT NULL,
    supplier_total NUMERIC(12, 2) NOT NULL,
    quote_currency VARCHAR(3) NOT NULL,
    exchange_rate_to_quote NUMERIC(14, 6) NOT NULL,
    selling_total NUMERIC(12, 2) NOT NULL,
    cancellation_policy TEXT
);

CREATE TABLE change_requests (
    id BIGSERIAL PRIMARY KEY,
    requested_by_user_id BIGINT NOT NULL REFERENCES app_users(id),
    reviewed_by_user_id BIGINT REFERENCES app_users(id),
    entity_type VARCHAR(80) NOT NULL,
    entity_id BIGINT NOT NULL,
    action VARCHAR(40) NOT NULL,
    status VARCHAR(40) NOT NULL,
    proposed_payload TEXT,
    reason TEXT,
    review_note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reviewed_at TIMESTAMPTZ
);

CREATE TABLE email_logs (
    id BIGSERIAL PRIMARY KEY,
    itinerary_version_id BIGINT NOT NULL REFERENCES itinerary_versions(id),
    recipient VARCHAR(180) NOT NULL,
    subject VARCHAR(240) NOT NULL,
    status VARCHAR(40) NOT NULL,
    error_message TEXT,
    sent_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO countries (name, iso_code) VALUES ('Thailand', 'TH')
ON CONFLICT (name) DO NOTHING;

INSERT INTO cities (country_id, name)
SELECT id, city_name
FROM countries
CROSS JOIN (VALUES ('Bangkok'), ('Pattaya'), ('Phuket'), ('Chiang Mai'), ('Krabi')) AS seed(city_name)
WHERE countries.name = 'Thailand'
ON CONFLICT (country_id, name) DO NOTHING;
