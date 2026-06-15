INSERT INTO users (
    id,
    nickname,
    target_kcal,
    macro_carb_pct,
    macro_protein_pct,
    macro_fat_pct,
    is_onboarded
)
VALUES
    (1, '목표있는사용자', 2000, 50, 25, 25, TRUE),
    (2, '목표없는사용자', NULL, NULL, NULL, NULL, FALSE);

INSERT INTO meal_entry (
    id,
    user_id,
    eaten_at,
    slot,
    status,
    kcal,
    carb_g,
    protein_g,
    fat_g
)
VALUES
    (1, 1, '2026-06-10 08:00:00', 'breakfast', 'done',
     500, 62.5, 31.25, 13.875),
    (2, 1, '2026-06-10 12:00:00', 'lunch', 'done',
     500, 62.5, 31.25, 13.875),
    (3, 1, '2026-06-10 16:00:00', 'snack', 'done',
     500, 62.5, 31.25, 13.875),
    (4, 1, '2026-06-10 20:00:00', 'custom', 'done',
     500, 62.5, 31.25, 13.875),
    (5, 1, '2026-06-10 22:00:00', 'dinner', 'failed',
     900, 100, 50, 30),
    (6, 1, '2026-06-11 08:00:00', 'breakfast', 'done',
     700, 80, 40, 20),
    (7, 2, '2026-06-10 12:30:00', 'lunch', 'done',
     500, 60, 30, 15);
