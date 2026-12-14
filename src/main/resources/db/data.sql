-- Начальные данные. Загружаются автоматически один раз - при запуске на пустой базе.
-- Даты вычисляются относительно текущего дня, поэтому туры всегда актуальны.
-- Пароли тестовых пользователей: admin / admin123, manager1 и manager2 / manager123 (в базе хранятся только хеши).

INSERT INTO users (username, full_name, role, password_hash, password_salt, created_at) VALUES
    ('admin', 'Администратор системы', 'ADMIN', 'RF7piZ8Y32qU3w2ArbpDQIuo4CCUeRlZLwFP3sYSqgU=', 'mKb1A6t8w85nCX69UGKNkg==', DATEADD(DAY, -120, LOCALTIMESTAMP)),
    ('manager1', 'Иван Петров', 'MANAGER', 'mP9rJPZhV1H9BnA7Icikcv6g/8opmmfSTvGSOyOsGxs=', 'Kacblk69NWCncZcsbl6kHw==', DATEADD(DAY, -120, LOCALTIMESTAMP)),
    ('manager2', 'Анна Сидорова', 'MANAGER', 'A+WzvOW1p3JblOtcYk/WEu7M9U+wiiflwbl6W/j6n7s=', '/yjkWX7hEXyuLj6sd5dBwQ==', DATEADD(DAY, -120, LOCALTIMESTAMP));

INSERT INTO countries (name, iso_code) VALUES
    ('Турция', 'TR'),
    ('Египет', 'EG'),
    ('ОАЭ', 'AE'),
    ('Греция', 'GR'),
    ('Испания', 'ES'),
    ('Таиланд', 'TH');

INSERT INTO hotels (country_id, name, city, stars) VALUES
    ((SELECT id FROM countries WHERE name = 'Турция'), 'Belek Palace', 'Белек', 5),
    ((SELECT id FROM countries WHERE name = 'Турция'), 'Kemer Sun Resort', 'Кемер', 4),
    ((SELECT id FROM countries WHERE name = 'Турция'), 'Alanya Bay Hotel', 'Аланья', 4),
    ((SELECT id FROM countries WHERE name = 'Египет'), 'Sunrise Coral Hurghada', 'Хургада', 5),
    ((SELECT id FROM countries WHERE name = 'Египет'), 'Sharm Palm Garden', 'Шарм-эль-Шейх', 4),
    ((SELECT id FROM countries WHERE name = 'ОАЭ'), 'Dubai Marina Stay', 'Дубай', 5),
    ((SELECT id FROM countries WHERE name = 'Греция'), 'Crete Blue Wave', 'Крит', 4),
    ((SELECT id FROM countries WHERE name = 'Греция'), 'Rhodes Olive Garden', 'Родос', 3),
    ((SELECT id FROM countries WHERE name = 'Испания'), 'Costa Dorada Palace', 'Салоу', 4),
    ((SELECT id FROM countries WHERE name = 'Таиланд'), 'Phuket Lagoon Resort', 'Пхукет', 5);

INSERT INTO clients (full_name, passport_number, phone, email, created_at) VALUES
    ('Иванов Иван Иванович', 'MP1234567', '+375291112233', 'ivanov@mail.com', DATEADD(DAY, -90, LOCALTIMESTAMP)),
    ('Петрова Мария Сергеевна', 'MP2345678', '+375293334455', 'petrova@mail.com', DATEADD(DAY, -90, LOCALTIMESTAMP)),
    ('Сидоров Алексей Петрович', 'KH3456789', '+375447778899', 'sidorov@mail.com', DATEADD(DAY, -90, LOCALTIMESTAMP)),
    ('Козлова Елена Викторовна', 'AB4567890', '+375256667788', 'kozlova@mail.com', DATEADD(DAY, -90, LOCALTIMESTAMP)),
    ('Новиков Дмитрий Андреевич', 'MC5678901', '+375298889900', 'novikov@mail.com', DATEADD(DAY, -90, LOCALTIMESTAMP));

INSERT INTO tours (hotel_id, start_date, end_date, price, seats_total, seats_available, status) VALUES
    ((SELECT id FROM hotels WHERE name = 'Belek Palace'), DATEADD(DAY, 30, CURRENT_DATE), DATEADD(DAY, 37, CURRENT_DATE), 1450.00, 20, 16, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Belek Palace'), DATEADD(DAY, 75, CURRENT_DATE), DATEADD(DAY, 85, CURRENT_DATE), 2100.00, 20, 20, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Kemer Sun Resort'), DATEADD(DAY, 20, CURRENT_DATE), DATEADD(DAY, 27, CURRENT_DATE), 980.00, 30, 28, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Alanya Bay Hotel'), DATEADD(DAY, 45, CURRENT_DATE), DATEADD(DAY, 55, CURRENT_DATE), 1250.00, 25, 25, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Sunrise Coral Hurghada'), DATEADD(DAY, 15, CURRENT_DATE), DATEADD(DAY, 22, CURRENT_DATE), 890.00, 40, 37, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Sunrise Coral Hurghada'), DATEADD(DAY, 90, CURRENT_DATE), DATEADD(DAY, 104, CURRENT_DATE), 1700.00, 40, 40, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Sharm Palm Garden'), DATEADD(DAY, 25, CURRENT_DATE), DATEADD(DAY, 32, CURRENT_DATE), 1020.00, 30, 30, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Dubai Marina Stay'), DATEADD(DAY, 60, CURRENT_DATE), DATEADD(DAY, 65, CURRENT_DATE), 1900.00, 15, 13, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Dubai Marina Stay'), DATEADD(DAY, 120, CURRENT_DATE), DATEADD(DAY, 127, CURRENT_DATE), 2300.00, 15, 15, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Crete Blue Wave'), DATEADD(DAY, 40, CURRENT_DATE), DATEADD(DAY, 50, CURRENT_DATE), 1650.00, 20, 20, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Rhodes Olive Garden'), DATEADD(DAY, 80, CURRENT_DATE), DATEADD(DAY, 87, CURRENT_DATE), 1380.00, 24, 24, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Costa Dorada Palace'), DATEADD(DAY, 55, CURRENT_DATE), DATEADD(DAY, 63, CURRENT_DATE), 1500.00, 30, 30, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Phuket Lagoon Resort'), DATEADD(DAY, 100, CURRENT_DATE), DATEADD(DAY, 112, CURRENT_DATE), 2450.00, 16, 16, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Kemer Sun Resort'), DATEADD(DAY, 5, CURRENT_DATE), DATEADD(DAY, 12, CURRENT_DATE), 900.00, 2, 0, 'ACTIVE'),
    ((SELECT id FROM hotels WHERE name = 'Sharm Palm Garden'), DATEADD(DAY, -60, CURRENT_DATE), DATEADD(DAY, -50, CURRENT_DATE), 1000.00, 30, 28, 'COMPLETED');

-- Журнал путёвок. Количество свободных мест в турах выше согласовано с этими записями.
INSERT INTO bookings (tour_id, client_id, manager_id, persons_count, discount_percent, total_price, status, created_at, paid_at) VALUES
    ((SELECT t.id FROM tours t JOIN hotels h ON h.id = t.hotel_id WHERE h.name = 'Belek Palace' AND t.start_date = DATEADD(DAY, 30, CURRENT_DATE)), (SELECT id FROM clients WHERE passport_number = 'MP1234567'), (SELECT id FROM users WHERE username = 'manager1'), 4, 5.00, 5510.00, 'PAID', DATEADD(DAY, -10, LOCALTIMESTAMP), DATEADD(DAY, -9, LOCALTIMESTAMP)),
    ((SELECT t.id FROM tours t JOIN hotels h ON h.id = t.hotel_id WHERE h.name = 'Kemer Sun Resort' AND t.start_date = DATEADD(DAY, 20, CURRENT_DATE)), (SELECT id FROM clients WHERE passport_number = 'MP2345678'), (SELECT id FROM users WHERE username = 'manager1'), 2, 0.00, 1960.00, 'NEW', DATEADD(DAY, -1, LOCALTIMESTAMP), NULL),
    ((SELECT t.id FROM tours t JOIN hotels h ON h.id = t.hotel_id WHERE h.name = 'Sunrise Coral Hurghada' AND t.start_date = DATEADD(DAY, 15, CURRENT_DATE)), (SELECT id FROM clients WHERE passport_number = 'KH3456789'), (SELECT id FROM users WHERE username = 'manager2'), 3, 0.00, 2670.00, 'PAID', DATEADD(DAY, -20, LOCALTIMESTAMP), DATEADD(DAY, -19, LOCALTIMESTAMP)),
    ((SELECT t.id FROM tours t JOIN hotels h ON h.id = t.hotel_id WHERE h.name = 'Dubai Marina Stay' AND t.start_date = DATEADD(DAY, 60, CURRENT_DATE)), (SELECT id FROM clients WHERE passport_number = 'AB4567890'), (SELECT id FROM users WHERE username = 'manager2'), 2, 3.00, 3686.00, 'PAID', DATEADD(DAY, -5, LOCALTIMESTAMP), DATEADD(DAY, -4, LOCALTIMESTAMP)),
    ((SELECT t.id FROM tours t JOIN hotels h ON h.id = t.hotel_id WHERE h.name = 'Kemer Sun Resort' AND t.start_date = DATEADD(DAY, 5, CURRENT_DATE)), (SELECT id FROM clients WHERE passport_number = 'MC5678901'), (SELECT id FROM users WHERE username = 'manager1'), 2, 0.00, 1800.00, 'PAID', DATEADD(DAY, -35, LOCALTIMESTAMP), DATEADD(DAY, -34, LOCALTIMESTAMP)),
    ((SELECT t.id FROM tours t JOIN hotels h ON h.id = t.hotel_id WHERE h.name = 'Sharm Palm Garden' AND t.start_date = DATEADD(DAY, -60, CURRENT_DATE)), (SELECT id FROM clients WHERE passport_number = 'MP1234567'), (SELECT id FROM users WHERE username = 'manager2'), 2, 0.00, 2000.00, 'COMPLETED', DATEADD(DAY, -80, LOCALTIMESTAMP), DATEADD(DAY, -79, LOCALTIMESTAMP)),
    ((SELECT t.id FROM tours t JOIN hotels h ON h.id = t.hotel_id WHERE h.name = 'Sharm Palm Garden' AND t.start_date = DATEADD(DAY, 25, CURRENT_DATE)), (SELECT id FROM clients WHERE passport_number = 'MP2345678'), (SELECT id FROM users WHERE username = 'manager1'), 1, 0.00, 1020.00, 'CANCELLED', DATEADD(DAY, -12, LOCALTIMESTAMP), NULL);

-- По одному договору на каждую путёвку.
INSERT INTO contracts (booking_id, contract_number, amount, status, signed_date, created_at)
SELECT b.id,
       'CT-' || CAST(EXTRACT(YEAR FROM b.created_at) AS VARCHAR) || '-' || LPAD(CAST(b.id AS VARCHAR), 6, '0'),
       b.total_price,
       CASE b.status WHEN 'NEW' THEN 'DRAFT' WHEN 'CANCELLED' THEN 'TERMINATED' ELSE 'SIGNED' END,
       CASE WHEN b.status IN ('PAID', 'COMPLETED') THEN CAST(b.paid_at AS DATE) ELSE NULL END,
       b.created_at
FROM bookings b;
