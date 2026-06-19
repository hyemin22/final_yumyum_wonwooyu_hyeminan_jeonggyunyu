INSERT INTO recipe (
    id, title, source, source_url, cook_minutes,
    difficulty, save_count, status, created_at
)
VALUES
    -- '고단백' 태그 매칭 대상 (저장 수 오름차순으로 넣어 인기순 정렬 검증)
    (1, '닭가슴살 샐러드', 'youtube', 'https://example.com/1',
     15, 'easy', 10, 'live', '2026-06-01 00:00:00'),
    (2, '두부조림', 'youtube', 'https://example.com/2',
     30, 'medium', 30, 'live', '2026-06-02 00:00:00'),
    -- 제목 자체에 키워드가 들어있는 경우(태그 없이도 매칭되어야 함)
    (3, '고단백 두유', 'youtube', 'https://example.com/3',
     5, 'easy', 20, 'live', '2026-06-03 00:00:00'),
    -- 키워드와 무관하지만 인기 많은 레시피 (폴백 조회 검증용)
    (4, '비빔밥', 'youtube', 'https://example.com/4',
     30, 'hard', 50, 'live', '2026-06-04 00:00:00'),
    -- review 상태 — 어떤 조회에도 노출되면 안 됨
    (5, '검토 중 고단백 도시락', 'youtube', 'https://example.com/5',
     10, 'easy', 100, 'review', '2026-06-05 00:00:00'),
    -- exclude 검증용
    (6, '고단백 닭가슴살 스테이크', 'youtube', 'https://example.com/6',
     20, 'medium', 5, 'live', '2026-06-06 00:00:00');

INSERT INTO tag (id, name)
VALUES
    (1, '고단백'),
    (2, '한식');

INSERT INTO recipe_tag (recipe_id, tag_id)
VALUES
    (1, 1),
    (2, 1),
    (5, 1),
    (6, 1);
