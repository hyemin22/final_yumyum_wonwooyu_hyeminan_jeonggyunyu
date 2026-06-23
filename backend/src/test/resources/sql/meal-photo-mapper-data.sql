-- 사용자 3: done+사진 3건(포함), analyzing 1건·사진 없음 1건(제외) / 사용자 9: done+사진 1건(타인, 제외).
INSERT INTO meal_entry
    (id, user_id, eaten_at, slot, slot_label, photo_url, status, kcal, carb_g, protein_g, fat_g, created_at)
VALUES
    (1, 3, '2026-06-14 08:00:00', 'breakfast', NULL, 'meals/m1.jpg', 'done',      400, 40, 20, 10, '2026-06-14 08:01:00'),
    (2, 3, '2026-06-14 12:00:00', 'lunch',     NULL, 'meals/m2.jpg', 'done',      240, 30, 10, 5,  '2026-06-14 12:01:00'),
    (3, 3, '2026-06-15 19:00:00', 'dinner',    NULL, 'meals/m3.jpg', 'done',      500, 50, 25, 15, '2026-06-15 19:01:00'),
    (4, 3, '2026-06-16 08:00:00', 'breakfast', NULL, 'meals/m4.jpg', 'analyzing', NULL, NULL, NULL, NULL, '2026-06-16 08:01:00'),
    (5, 3, '2026-06-16 12:00:00', 'lunch',     NULL, NULL,           'done',      300, 30, 15, 8,  '2026-06-16 12:01:00'),
    (6, 9, '2026-06-14 08:00:00', 'breakfast', NULL, 'meals/m9.jpg', 'done',      350, 35, 18, 9,  '2026-06-14 08:01:00');
