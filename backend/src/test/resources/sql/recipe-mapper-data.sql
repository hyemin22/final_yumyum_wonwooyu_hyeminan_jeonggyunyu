INSERT INTO recipe (
    id, title, source, source_url, cook_minutes,
    difficulty, save_count, status, created_at
)
VALUES
    (1, '김치찌개', 'youtube', 'https://example.com/1',
     15, 'easy', 10, 'live', '2026-06-01 00:00:00'),
    (2, '된장국', 'youtube', 'https://example.com/2',
     30, 'medium', 20, 'live', '2026-06-02 00:00:00'),
    (3, '비빔밥', 'youtube', 'https://example.com/3',
     30, 'hard', 20, 'live', '2026-06-03 00:00:00'),
    (4, '검토 중 국밥', 'youtube', 'https://example.com/4',
     5, 'easy', 100, 'review', '2026-06-04 00:00:00'),
    (5, '잡채', 'youtube', 'https://example.com/5',
     60, 'easy', 5, 'live', '2026-06-03 00:00:00'),
    (6, '김밥', 'youtube', 'https://example.com/6',
     NULL, 'medium', 20, 'live', '2026-06-05 00:00:00'),
    (7, '떡볶이', 'youtube', 'https://example.com/7',
     10, 'hard', 30, 'live', '2026-06-06 00:00:00'),
    (8, '불고기', 'youtube', 'https://example.com/8',
     NULL, 'easy', 15, 'live', '2026-06-07 00:00:00');

INSERT INTO tag (id, name)
VALUES
    (1, '한식'),
    (2, '국물');

INSERT INTO recipe_tag (recipe_id, tag_id)
VALUES
    (1, 1), (1, 2),
    (2, 1), (2, 2),
    (3, 1),
    (4, 1), (4, 2);
