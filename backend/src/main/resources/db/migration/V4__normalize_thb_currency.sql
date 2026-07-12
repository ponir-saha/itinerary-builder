UPDATE hotel_room_prices
SET currency = 'THB';

UPDATE tours
SET currency = 'THB';

UPDATE transports
SET currency = 'THB';

UPDATE itineraries
SET quote_currency = 'THB';

UPDATE itinerary_items item
SET supplier_currency = 'THB',
    quote_currency = 'THB',
    exchange_rate_to_quote = 1.000000,
    supplier_total = ROUND((item.supplier_unit_price * item.quantity)::numeric, 2),
    selling_total = ROUND((item.supplier_unit_price * item.quantity * (1 + COALESCE(version.agent_margin_percent, 0) / 100))::numeric, 2)
FROM itinerary_versions version
WHERE item.version_id = version.id;

UPDATE itinerary_versions version
SET exchange_rate_to_quote = 1.000000,
    supplier_total = totals.supplier_total,
    selling_total = totals.selling_total
FROM (
    SELECT version_id,
           ROUND(SUM(supplier_total)::numeric, 2) AS supplier_total,
           ROUND(SUM(selling_total)::numeric, 2) AS selling_total
    FROM itinerary_items
    GROUP BY version_id
) totals
WHERE version.id = totals.version_id;
