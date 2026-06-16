INSERT INTO meal_entry
    (id, user_id, eaten_at, slot, photo_url, status, kcal, carb_g, protein_g, fat_g)
VALUES
    (1, 3, '2026-06-14 08:00:00', 'breakfast', 'meals/m1.jpg', 'done', 400, 40, 20, 10),
    (2, 3, '2026-06-14 12:00:00', 'lunch',     'meals/m2.jpg', 'done', 240, 30, 10, 5),
    (3, 3, '2026-06-15 19:00:00', 'dinner',    'meals/m3.jpg', 'done', 500, 50, 25, 15);

-- story 1: 2026-06-14, 끼니 2건(순서 m2 → m1) / story 2: 2026-06-15, 끼니 1건
INSERT INTO story
    (id, user_id, kind, story_date, total_kcal, carb_g, protein_g, fat_g, created_at)
VALUES
    (1, 3, 'today', '2026-06-14', 640, 70, 30, 15, '2026-06-14 20:00:00'),
    (2, 3, 'today', '2026-06-15', 500, 50, 25, 15, '2026-06-15 20:00:00');

INSERT INTO story_meal (story_id, meal_entry_id, order_idx)
VALUES
    (1, 2, 0),
    (1, 1, 1),
    (2, 3, 0);
