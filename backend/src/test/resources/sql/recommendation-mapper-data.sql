-- 지배 매크로(kcal 기여 최대) 매칭 검증용 매크로 함량을 함께 부여한다.
-- 제목/태그의 '고단백' 표기는 더 이상 매칭에 쓰이지 않는다(과거 키워드 LIKE 매칭 시절의 이름이 남아있을 뿐).
INSERT INTO recipe (
    id, title, source, source_url, cook_minutes,
    difficulty, save_count, status, created_at,
    carb_g, protein_g, fat_g
)
VALUES
    -- 단백질 지배(protein_g*4가 최대) — 저장 수 오름차순으로 넣어 인기순 정렬 검증
    (1, '닭가슴살 샐러드', 'youtube', 'https://example.com/1',
     15, 'easy', 10, 'live', '2026-06-01 00:00:00',
     5, 30, 2),
    (2, '두부조림', 'youtube', 'https://example.com/2',
     30, 'medium', 30, 'live', '2026-06-02 00:00:00',
     10, 25, 3),
    (3, '고단백 두유', 'youtube', 'https://example.com/3',
     5, 'easy', 20, 'live', '2026-06-03 00:00:00',
     8, 20, 1),
    -- 탄수화물 지배 — 단백질 매칭에서는 제외되고, 인기 많은 레시피(폴백 조회 검증용)이기도 함
    (4, '비빔밥', 'youtube', 'https://example.com/4',
     30, 'hard', 50, 'live', '2026-06-04 00:00:00',
     80, 10, 5),
    -- review 상태 — 어떤 조회에도 노출되면 안 됨
    (5, '검토 중 고단백 도시락', 'youtube', 'https://example.com/5',
     10, 'easy', 100, 'review', '2026-06-05 00:00:00',
     5, 50, 2),
    -- exclude 검증용(단백질 지배)
    (6, '고단백 닭가슴살 스테이크', 'youtube', 'https://example.com/6',
     20, 'medium', 5, 'live', '2026-06-06 00:00:00',
     6, 22, 2),
    -- 매크로 컬럼이 전부 NULL인 공개 레시피 — 지배 매크로 매칭에서는 제외되고 폴백 조회에만 등장해야 함
    (7, '저영양 다이어트 죽', 'youtube', 'https://example.com/7',
     25, 'medium', 15, 'live', '2026-06-07 00:00:00',
     NULL, NULL, NULL);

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
