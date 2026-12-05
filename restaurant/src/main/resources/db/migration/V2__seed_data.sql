-- =====================================================================
-- V2: начальные данные — три ресторана сети и их столики.
-- Пользователи admin и guest создаются в AppInitializer (пароли хешируются BCrypt).
-- =====================================================================

INSERT INTO restaurants (name, theme, description, city, address, phone,
                         open_time, close_time, image_url, menu_image_url)
VALUES ('Мама в Риме', 'Как дома. Только в Риме',
        'Уютный семейный ресторан с домашней итальянской кухней и залами на двух этажах.',
        'Москва', 'ул. Тверская, 10', '+7 (495) 111-11-11',
        '10:00', '23:00', '/images/restaurant1.jpg', '/images/menu1.jpg'),
       ('Папа в Милане', 'Вкус большого итальянского города',
        'Атмосферный ресторан с основным залом и летней верандой.',
        'Москва', 'Пятницкая ул., 25', '+7 (495) 222-22-22',
        '10:00', '23:00', '/images/restaurant2.jpg', '/images/menu2.jpg'),
       ('Ресторан 3', 'Ресторан с игровой комнатой',
        'Ресторан с залом и отдельной комнатой с PS5 для компании.',
        'Москва', 'ул. Арбат, 5', '+7 (495) 333-33-33',
        '10:00', '23:00', '/images/restaurant3.jpg', '/images/menu3.jpg');

-- ===== Мама в Риме: зал на 1 и 2 этаже =====
INSERT INTO restaurant_tables (restaurant_id, number, seats, zone, is_active)
SELECT r.id, t.number, t.seats, t.zone, TRUE
FROM restaurants r,
     (VALUES (1, 2, 'FLOOR_1'),
             (2, 4, 'FLOOR_1'),
             (3, 4, 'FLOOR_1'),
             (4, 6, 'FLOOR_1'),
             (5, 2, 'FLOOR_2'),
             (6, 4, 'FLOOR_2'),
             (7, 8, 'FLOOR_2')) AS t(number, seats, zone)
WHERE r.name = 'Мама в Риме'
ORDER BY t.number;

-- ===== Папа в Милане: зал + веранда =====
INSERT INTO restaurant_tables (restaurant_id, number, seats, zone, is_active)
SELECT r.id, t.number, t.seats, t.zone, TRUE
FROM restaurants r,
     (VALUES (1, 2, 'HALL'),
             (2, 4, 'HALL'),
             (3, 6, 'HALL'),
             (4, 2, 'VERANDA'),
             (5, 4, 'VERANDA'),
             (6, 4, 'VERANDA')) AS t(number, seats, zone)
WHERE r.name = 'Папа в Милане'
ORDER BY t.number;

-- ===== Ресторан 3: зал + комната с PS5 (вся комната бронируется целиком) =====
INSERT INTO restaurant_tables (restaurant_id, number, seats, zone, is_active)
SELECT r.id, t.number, t.seats, t.zone, TRUE
FROM restaurants r,
     (VALUES (1, 2, 'HALL'),
             (2, 4, 'HALL'),
             (3, 4, 'HALL'),
             (4, 6, 'HALL'),
             (10, 8, 'PS5_ROOM')) AS t(number, seats, zone)
WHERE r.name = 'Ресторан 3'
ORDER BY t.number;
