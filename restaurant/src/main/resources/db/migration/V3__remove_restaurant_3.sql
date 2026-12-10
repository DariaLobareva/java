-- =====================================================================
-- V3: удаление ресторана «Ресторан 3» (у него не было своего названия)
-- вместе со столиками, бронированиями и отзывами, а также зоны PS5_ROOM,
-- которая использовалась только в этом ресторане.
-- =====================================================================

DELETE FROM reviews
WHERE booking_id IN (SELECT b.id
                     FROM bookings b
                              JOIN restaurant_tables t ON t.id = b.table_id
                              JOIN restaurants r ON r.id = t.restaurant_id
                     WHERE r.name = 'Ресторан 3' OR t.zone = 'PS5_ROOM');

DELETE FROM bookings
WHERE table_id IN (SELECT t.id
                   FROM restaurant_tables t
                            JOIN restaurants r ON r.id = t.restaurant_id
                   WHERE r.name = 'Ресторан 3' OR t.zone = 'PS5_ROOM');

DELETE FROM restaurant_tables
WHERE zone = 'PS5_ROOM'
   OR restaurant_id IN (SELECT id FROM restaurants WHERE name = 'Ресторан 3');

DELETE FROM restaurants WHERE name = 'Ресторан 3';

ALTER TABLE restaurant_tables DROP CONSTRAINT restaurant_tables_zone_check;
ALTER TABLE restaurant_tables ADD CONSTRAINT restaurant_tables_zone_check
    CHECK (zone IN ('FLOOR_1', 'FLOOR_2', 'HALL', 'VERANDA'));
