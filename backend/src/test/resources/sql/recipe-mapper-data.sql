INSERT INTO recipe
    (id, title, source, source_url, status, created_at)
VALUES
    (1, '김치찌개', 'youtube', 'https://example.com/1',
     'live', '2026-06-01 00:00:00'),
    (2, '된장국', 'youtube', 'https://example.com/2',
     'live', '2026-06-02 00:00:00'),
    (3, '비빔밥', 'youtube', 'https://example.com/3',
     'live', '2026-06-03 00:00:00'),
    (4, '검토 중 국밥', 'youtube', 'https://example.com/4',
     'review', '2026-06-04 00:00:00');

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
