ALTER TABLE hotels ADD COLUMN star_rating INTEGER NOT NULL DEFAULT 3;

WITH hotel_seed(city_name, hotel_name, star_rating, location, address, breakfast, child_policy, extra_bed_policy, cancellation_policy, room_type, persons, children, currency, price) AS (
    VALUES
    ('Bangkok', 'Sukhumvit Grand Residence', 5, 'Sukhumvit', 'Sukhumvit Road, Bangkok', TRUE, 'Child under 6 shares bed free.', 'Extra bed THB 1200 per night.', 'Free cancellation until 7 days before check-in.', 'Deluxe King', 2, 1, 'THB', 5200.00),
    ('Bangkok', 'Riverside Orchid Hotel', 4, 'Chao Phraya Riverside', 'Charoen Krung Road, Bangkok', TRUE, 'Child under 5 shares bed free.', 'Extra bed THB 900 per night.', 'One night charge inside 5 days.', 'River View Twin', 2, 1, 'THB', 3900.00),
    ('Bangkok', 'Silom City Stay', 3, 'Silom', 'Silom Road, Bangkok', TRUE, 'Child under 4 shares bed free.', 'Extra bed THB 700 per night.', 'Non-refundable inside 3 days.', 'Superior Room', 2, 1, 'THB', 2400.00),
    ('Bangkok', 'Pratunam Family Suites', 4, 'Pratunam', 'Phetchaburi Road, Bangkok', TRUE, 'Child under 8 shares bed free.', 'Extra bed THB 950 per night.', 'Free cancellation until 5 days before check-in.', 'Family Suite', 4, 2, 'THB', 4300.00),
    ('Bangkok', 'Ari Boutique Hotel', 3, 'Ari', 'Phahon Yothin Road, Bangkok', FALSE, 'Child policy on request.', 'Extra bed THB 600 per night.', 'One night charge inside 4 days.', 'Studio Room', 2, 0, 'THB', 2100.00),

    ('Phuket', 'Patong Beachfront Resort', 5, 'Patong Beach', 'Thawewong Road, Phuket', TRUE, 'Child under 6 shares bed free.', 'Extra bed THB 1400 per night.', 'Free cancellation until 10 days before check-in.', 'Sea View Deluxe', 2, 1, 'THB', 6100.00),
    ('Phuket', 'Kata Palm Retreat', 4, 'Kata', 'Kata Road, Phuket', TRUE, 'Child under 5 shares bed free.', 'Extra bed THB 1000 per night.', 'One night charge inside 7 days.', 'Pool Access Room', 2, 1, 'THB', 4700.00),
    ('Phuket', 'Old Town Heritage Inn', 3, 'Phuket Old Town', 'Dibuk Road, Phuket', TRUE, 'Child under 4 shares bed free.', 'Extra bed THB 650 per night.', 'Non-refundable inside 3 days.', 'Heritage Room', 2, 1, 'THB', 2300.00),
    ('Phuket', 'Karon Hill View Hotel', 4, 'Karon', 'Patak Road, Phuket', TRUE, 'Child under 7 shares bed free.', 'Extra bed THB 950 per night.', 'Free cancellation until 5 days before check-in.', 'Hill View Room', 2, 1, 'THB', 3600.00),
    ('Phuket', 'Rawai Garden Villas', 5, 'Rawai', 'Rawai Beach Road, Phuket', FALSE, 'Child policy on request.', 'Extra bed THB 1500 per night.', 'Two nights charge inside 7 days.', 'Garden Villa', 4, 2, 'THB', 7200.00),

    ('Chiang Mai', 'Nimman Art Hotel', 4, 'Nimman', 'Nimmanhaemin Road, Chiang Mai', TRUE, 'Child under 6 shares bed free.', 'Extra bed THB 850 per night.', 'Free cancellation until 5 days before check-in.', 'Art Deluxe', 2, 1, 'THB', 3200.00),
    ('Chiang Mai', 'Old City Lanna Resort', 5, 'Old City', 'Ratchadamnoen Road, Chiang Mai', TRUE, 'Child under 6 shares bed free.', 'Extra bed THB 1200 per night.', 'Free cancellation until 7 days before check-in.', 'Lanna Suite', 2, 1, 'THB', 5400.00),
    ('Chiang Mai', 'Night Bazaar Comfort Inn', 3, 'Night Bazaar', 'Chang Klan Road, Chiang Mai', TRUE, 'Child under 4 shares bed free.', 'Extra bed THB 600 per night.', 'Non-refundable inside 3 days.', 'Superior Twin', 2, 1, 'THB', 1900.00),
    ('Chiang Mai', 'Mae Rim Mountain Lodge', 4, 'Mae Rim', 'Mae Rim Road, Chiang Mai', TRUE, 'Child under 7 shares bed free.', 'Extra bed THB 900 per night.', 'One night charge inside 5 days.', 'Mountain View Room', 2, 1, 'THB', 4100.00),
    ('Chiang Mai', 'Ping River Boutique Stay', 3, 'Ping River', 'Charoen Prathet Road, Chiang Mai', FALSE, 'Child policy on request.', 'Extra bed THB 550 per night.', 'Free cancellation until 4 days before check-in.', 'Boutique Room', 2, 0, 'THB', 2200.00)
),
inserted_hotels AS (
    INSERT INTO hotels (city_id, name, star_rating, location, address, breakfast_included, child_policy, extra_bed_policy, cancellation_policy)
    SELECT c.id, s.hotel_name, s.star_rating, s.location, s.address, s.breakfast, s.child_policy, s.extra_bed_policy, s.cancellation_policy
    FROM hotel_seed s
    JOIN cities c ON c.name = s.city_name
    RETURNING id, name
),
inserted_rooms AS (
    INSERT INTO hotel_rooms (hotel_id, room_type, max_persons, max_children, extra_bed_available)
    SELECT h.id, s.room_type, s.persons, s.children, TRUE
    FROM inserted_hotels h
    JOIN hotel_seed s ON s.hotel_name = h.name
    RETURNING id, hotel_id
)
INSERT INTO hotel_room_prices (room_id, currency, price_per_night)
SELECT r.id, s.currency, s.price
FROM inserted_rooms r
JOIN inserted_hotels h ON h.id = r.hotel_id
JOIN hotel_seed s ON s.hotel_name = h.name;

WITH tour_seed(city_name, tour_name, description, currency, adult_price, child_price, cancellation_policy) AS (
    VALUES
    ('Bangkok', 'Safari World and Marine Park', 'Full day wildlife and marine show tour.', 'THB', 1650.00, 1250.00, 'Free cancellation until 72 hours before tour.'),
    ('Bangkok', 'Dream World Theme Park', 'Theme park entry with transfers.', 'THB', 1450.00, 1150.00, 'One day charge inside 48 hours.'),
    ('Bangkok', 'Grand Palace and Emerald Buddha', 'Half day temple and palace tour.', 'THB', 1200.00, 800.00, 'Free cancellation until 48 hours before tour.'),
    ('Bangkok', 'Chao Phraya Dinner Cruise', 'Evening dinner cruise on the river.', 'THB', 1900.00, 1400.00, 'Non-refundable inside 48 hours.'),
    ('Bangkok', 'Siam Amazing Park', 'Water park and amusement park day pass.', 'THB', 1300.00, 950.00, 'Free cancellation until 72 hours before tour.'),

    ('Phuket', 'Phi Phi Island Speedboat', 'Full day Phi Phi island tour by speedboat.', 'THB', 2600.00, 2100.00, 'Free cancellation until 72 hours before tour.'),
    ('Phuket', 'James Bond Island Canoe', 'Phang Nga Bay and canoeing tour.', 'THB', 2400.00, 1900.00, 'One day charge inside 48 hours.'),
    ('Phuket', 'Coral Island Day Trip', 'Beach day with shared speedboat.', 'THB', 1800.00, 1400.00, 'Free cancellation until 48 hours before tour.'),
    ('Phuket', 'Phuket City and Big Buddha', 'Half day city sightseeing tour.', 'THB', 1100.00, 800.00, 'Free cancellation until 24 hours before tour.'),
    ('Phuket', 'Fantasea Show', 'Evening cultural show ticket.', 'THB', 1700.00, 1300.00, 'Non-refundable after ticket issue.'),

    ('Chiang Mai', 'Doi Suthep Temple Tour', 'Half day Doi Suthep and viewpoint tour.', 'THB', 950.00, 650.00, 'Free cancellation until 48 hours before tour.'),
    ('Chiang Mai', 'Elephant Sanctuary Visit', 'Ethical elephant sanctuary day visit.', 'THB', 2500.00, 2000.00, 'One day charge inside 72 hours.'),
    ('Chiang Mai', 'Doi Inthanon National Park', 'Full day national park and waterfall tour.', 'THB', 2200.00, 1700.00, 'Free cancellation until 72 hours before tour.'),
    ('Chiang Mai', 'Thai Cooking Class', 'Half day market visit and cooking class.', 'THB', 1400.00, 1000.00, 'Free cancellation until 24 hours before class.'),
    ('Chiang Mai', 'Night Safari', 'Evening safari tour with transfers.', 'THB', 1500.00, 1100.00, 'Non-refundable inside 48 hours.')
)
INSERT INTO tours (city_id, name, description, currency, adult_price, child_price, cancellation_policy)
SELECT c.id, s.tour_name, s.description, s.currency, s.adult_price, s.child_price, s.cancellation_policy
FROM tour_seed s
JOIN cities c ON c.name = s.city_name;

WITH transport_seed(city_name, route_name, from_location, to_location, vehicle_type, passengers, luggage, duration_option, currency, price, cancellation_policy) AS (
    VALUES
    ('Bangkok', 'Suvarnabhumi Airport to Bangkok Hotel', 'Suvarnabhumi Airport', 'Bangkok Hotel', 'Sedan', 2, 2, 'One way', 'THB', 950.00, 'Free cancellation until 24 hours before pickup.'),
    ('Bangkok', 'Bangkok Hotel to Suvarnabhumi Airport', 'Bangkok Hotel', 'Suvarnabhumi Airport', 'SUV', 4, 4, 'One way', 'THB', 1250.00, 'Free cancellation until 24 hours before pickup.'),
    ('Bangkok', 'Bangkok City Van Charter 6 Hours', 'Bangkok Hotel', 'Bangkok City', 'Van', 6, 6, '6 hours', 'THB', 3200.00, 'One day charge inside 24 hours.'),
    ('Bangkok', 'Bangkok to Pattaya Transfer', 'Bangkok Hotel', 'Pattaya Hotel', 'Van', 6, 6, 'Intercity one way', 'THB', 3800.00, 'Free cancellation until 48 hours before pickup.'),
    ('Bangkok', 'Bangkok Full Day Charter', 'Bangkok Hotel', 'Bangkok City', 'Van', 8, 8, 'Full day', 'THB', 5200.00, 'One day charge inside 24 hours.'),

    ('Phuket', 'Phuket Airport to Patong Hotel', 'Phuket Airport', 'Patong Hotel', 'Sedan', 2, 2, 'One way', 'THB', 1000.00, 'Free cancellation until 24 hours before pickup.'),
    ('Phuket', 'Patong Hotel to Phuket Airport', 'Patong Hotel', 'Phuket Airport', 'SUV', 4, 4, 'One way', 'THB', 1300.00, 'Free cancellation until 24 hours before pickup.'),
    ('Phuket', 'Phuket City Van Charter 6 Hours', 'Phuket Hotel', 'Phuket City', 'Van', 6, 6, '6 hours', 'THB', 3600.00, 'One day charge inside 24 hours.'),
    ('Phuket', 'Phuket Beach Hopping Charter', 'Phuket Hotel', 'Kata Karon Patong', 'Van', 6, 6, 'Full day', 'THB', 4800.00, 'One day charge inside 24 hours.'),
    ('Phuket', 'Phuket to Krabi Transfer', 'Phuket Hotel', 'Krabi Hotel', 'Van', 6, 6, 'Intercity one way', 'THB', 5200.00, 'Free cancellation until 48 hours before pickup.'),

    ('Chiang Mai', 'Chiang Mai Airport to Hotel', 'Chiang Mai Airport', 'Chiang Mai Hotel', 'Sedan', 2, 2, 'One way', 'THB', 700.00, 'Free cancellation until 24 hours before pickup.'),
    ('Chiang Mai', 'Hotel to Chiang Mai Airport', 'Chiang Mai Hotel', 'Chiang Mai Airport', 'SUV', 4, 4, 'One way', 'THB', 950.00, 'Free cancellation until 24 hours before pickup.'),
    ('Chiang Mai', 'Chiang Mai City Charter 6 Hours', 'Chiang Mai Hotel', 'Chiang Mai City', 'Van', 6, 6, '6 hours', 'THB', 2800.00, 'One day charge inside 24 hours.'),
    ('Chiang Mai', 'Doi Suthep Half Day Transfer', 'Chiang Mai Hotel', 'Doi Suthep', 'Van', 6, 6, '3 hours', 'THB', 2200.00, 'Free cancellation until 24 hours before pickup.'),
    ('Chiang Mai', 'Chiang Mai Full Day Charter', 'Chiang Mai Hotel', 'Chiang Mai Province', 'Van', 8, 8, 'Full day', 'THB', 4300.00, 'One day charge inside 24 hours.')
)
INSERT INTO transports (city_id, route_name, from_location, to_location, vehicle_type, passenger_capacity, luggage_capacity, duration_option, currency, price, cancellation_policy)
SELECT c.id, s.route_name, s.from_location, s.to_location, s.vehicle_type, s.passengers, s.luggage, s.duration_option, s.currency, s.price, s.cancellation_policy
FROM transport_seed s
JOIN cities c ON c.name = s.city_name;
