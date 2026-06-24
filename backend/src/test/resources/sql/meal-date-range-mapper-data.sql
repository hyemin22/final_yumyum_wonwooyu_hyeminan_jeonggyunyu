-- 사용자 1, 2026-06-16:
--   id 1(done ✓) · id 2(done ✓) · id 3(failed ✗) · id 4(analyzing ✗) · id 5(uploaded ✗).
-- 사용자 2, 2026-06-16:
--   id 6(done ✗ — 다른 사용자).
-- 사용자 1, 2026-06-15:
--   id 7(done ✗ — 날짜 범위 밖).
INSERT INTO meal_entry
    (id, user_id, eaten_at, slot, slot_label, photo_url, status, kcal, carb_g, protein_g, fat_g, created_at)
VALUES
    (1, 1, '2026-06-16 08:00:00', 'breakfast', NULL, 'meals/m1.jpg', 'done',      400, 40.0, 20.0, 10.0, '2026-06-16 08:01:00'),
    (2, 1, '2026-06-16 12:00:00', 'lunch',     NULL, 'meals/m2.jpg', 'done',      600, 60.0, 30.0, 15.0, '2026-06-16 12:01:00'),
    (3, 1, '2026-06-16 19:00:00', 'dinner',    NULL, 'meals/m3.jpg', 'failed',    NULL, NULL, NULL, NULL, '2026-06-16 19:01:00'),
    (4, 1, '2026-06-16 20:00:00', 'snack',     NULL, 'meals/m4.jpg', 'analyzing', NULL, NULL, NULL, NULL, '2026-06-16 20:01:00'),
    (5, 1, '2026-06-16 21:00:00', 'snack',     NULL, 'meals/m5.jpg', 'uploaded',  NULL, NULL, NULL, NULL, '2026-06-16 21:01:00'),
    (6, 2, '2026-06-16 12:00:00', 'lunch',     NULL, 'meals/m6.jpg', 'done',      500, 50.0, 25.0, 12.0, '2026-06-16 12:01:00'),
    (7, 1, '2026-06-15 12:00:00', 'lunch',     NULL, 'meals/m7.jpg', 'done',      300, 30.0, 15.0, 8.0,  '2026-06-15 12:01:00');
