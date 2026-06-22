-- 사용자 3이 import한 영상 4건(모든 status) + 사용자 9의 영상 1건(live).
INSERT INTO recipe
    (id, uploader_user_id, title, source, source_url, status, save_count, created_at)
VALUES
    (1, 3, 'r1', 'youtube', 'https://yt/1', 'processing', 0, '2026-06-10 10:00:00'),
    (2, 3, 'r2', 'youtube', 'https://yt/2', 'review',     1, '2026-06-11 10:00:00'),
    (3, 3, 'r3', 'youtube', 'https://yt/3', 'live',       5, '2026-06-12 10:00:00'),
    (4, 3, 'r4', 'youtube', 'https://yt/4', 'failed',     0, '2026-06-13 10:00:00'),
    (5, 9, 'r5', 'youtube', 'https://yt/5', 'live',       9, '2026-06-12 10:00:00');

-- 사용자 3의 저장: live 레시피 5(타인) + processing 레시피 1(본인). 저장 개수는 live만 세므로 1건.
INSERT INTO saved_recipe (user_id, recipe_id, saved_at)
VALUES
    (3, 5, '2026-06-14 09:00:00'),
    (3, 1, '2026-06-14 09:01:00');
