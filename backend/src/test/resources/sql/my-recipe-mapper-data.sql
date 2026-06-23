-- 사용자 3의 영상: live 3건 + 비-live 3건(processing/review/failed) + 사용자 9의 live 1건.
-- 마이페이지 영상 탭은 게시 완료(live)만 노출하므로 비-live는 목록·개수 모두에서 제외된다.
INSERT INTO recipe
    (id, uploader_user_id, title, source, source_url, status, save_count, created_at)
VALUES
    (1, 3, 'r1', 'youtube', 'https://yt/1', 'live',       5, '2026-06-10 10:00:00'),
    (2, 3, 'r2', 'youtube', 'https://yt/2', 'processing', 0, '2026-06-11 10:00:00'),
    (3, 3, 'r3', 'youtube', 'https://yt/3', 'live',       1, '2026-06-12 10:00:00'),
    (4, 3, 'r4', 'youtube', 'https://yt/4', 'review',     0, '2026-06-13 10:00:00'),
    (5, 3, 'r5', 'youtube', 'https://yt/5', 'failed',     0, '2026-06-14 10:00:00'),
    (6, 3, 'r6', 'youtube', 'https://yt/6', 'live',       9, '2026-06-15 10:00:00'),
    (7, 9, 'r7', 'youtube', 'https://yt/7', 'live',       9, '2026-06-12 10:00:00');

-- 사용자 3의 저장: live 레시피 7(타인) + processing 레시피 2(본인). 저장 개수는 live만 세므로 1건.
INSERT INTO saved_recipe (user_id, recipe_id, saved_at)
VALUES
    (3, 7, '2026-06-16 09:00:00'),
    (3, 2, '2026-06-16 09:01:00');
