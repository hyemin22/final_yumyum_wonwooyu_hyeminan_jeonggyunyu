-- ============================================================================
-- dev 전용 레시피 시드 — 멱등(재실행 안전)
--
-- * 주입 경로: compose initdb(02-seed-dev.sql, 신규 볼륨) + ./dev seed(기존 볼륨, up 시 자동)
-- * 멱등 키: recipe.source_url prefix UNIQUE(768) — canonical watch URL만 사용(768자 미만)
-- * 전략: recipe는 ON DUPLICATE KEY UPDATE(시드 수정이 재실행으로 전파),
--   자식(recipe_ingredient/recipe_step/recipe_chapter/recipe_tag)은 DELETE 후 INSERT(수렴형),
--   tag는 INSERT IGNORE(uk_tag_name).
-- * MySQL 8.4: ODKU의 VALUES() 함수 제거됨 → 행 별칭(AS new) 문법 사용.
-- * 영상은 2026-06-12 oEmbed 실존·임베드 검증 완료(제목·duration·썸네일 실측).
--   영양·조리시간·난이도·재료·단계·챕터는 제품 컨셉(AI 분석 산출물)에 맞춘 추정치.
-- * save_count는 popular 정렬 변별용 임의값 — saved_recipe와의 정합은 dev에서 비필수.
-- ============================================================================

SET NAMES utf8mb4;
START TRANSACTION;

-- ── 태그 풀 ──────────────────────────────────────────────────────────────────
INSERT IGNORE INTO tag (name) VALUES
  ('한식'), ('간단'), ('자취'), ('밥'), ('면'),
  ('국물'), ('매콤'), ('전자레인지'), ('고기'), ('야식');

-- ── #1 김치찌개 — 백종원 PAIK JONG WON (407s) ────────────────────────────────
INSERT INTO recipe
  (uploader_user_id, title, source, source_url, duration_sec, thumbnail_url,
   kcal, carb_g, protein_g, fat_g, cook_minutes, difficulty, save_count, status)
VALUES
  (NULL, '초간단 김치찌개 ㅣ 백종원의 백종원 레시피', 'youtube',
   'https://www.youtube.com/watch?v=DnQ09ZZCjCs', 407,
   'https://i.ytimg.com/vi/DnQ09ZZCjCs/hqdefault.jpg',
   320, 18, 22, 16, 20, 'easy', 47, 'live')
AS new
ON DUPLICATE KEY UPDATE
  title=new.title, duration_sec=new.duration_sec, thumbnail_url=new.thumbnail_url,
  kcal=new.kcal, carb_g=new.carb_g, protein_g=new.protein_g, fat_g=new.fat_g,
  cook_minutes=new.cook_minutes, difficulty=new.difficulty,
  save_count=new.save_count, status=new.status;

SET @rid = (SELECT id FROM recipe WHERE source_url = 'https://www.youtube.com/watch?v=DnQ09ZZCjCs');

DELETE FROM recipe_ingredient WHERE recipe_id = @rid;
INSERT INTO recipe_ingredient (recipe_id, name, amount, unit, order_idx) VALUES
  (@rid, '신김치', 300, 'g', 1),
  (@rid, '돼지고기 앞다리살', 200, 'g', 2),
  (@rid, '대파', 1, '대', 3),
  (@rid, '고춧가루', 1, '큰술', 4),
  (@rid, '설탕', 0.5, '큰술', 5),
  (@rid, '물', 500, 'ml', 6);

DELETE FROM recipe_step WHERE recipe_id = @rid;
INSERT INTO recipe_step (recipe_id, order_idx, text) VALUES
  (@rid, 1, '돼지고기와 김치를 먹기 좋은 크기로 썬다.'),
  (@rid, 2, '냄비에 돼지고기를 넣고 중불에서 기름이 나올 때까지 볶는다.'),
  (@rid, 3, '김치와 고춧가루, 설탕을 넣고 함께 볶는다.'),
  (@rid, 4, '물을 붓고 센불에서 끓어오르면 중불로 줄여 15분간 끓인다.'),
  (@rid, 5, '대파를 넣고 한소끔 더 끓여 마무리한다.');

DELETE FROM recipe_chapter WHERE recipe_id = @rid;
INSERT INTO recipe_chapter (recipe_id, order_idx, start_sec, end_sec, title, thumbnail_url) VALUES
  (@rid, 1, 0, 45, '재료 손질', NULL),
  (@rid, 2, 45, 150, '고기·김치 볶기', NULL),
  (@rid, 3, 150, 330, '끓이기', NULL),
  (@rid, 4, 330, 407, '맛보기·마무리', NULL);

DELETE FROM recipe_tag WHERE recipe_id = @rid;
INSERT INTO recipe_tag (recipe_id, tag_id)
SELECT @rid, id FROM tag WHERE name IN ('한식', '국물', '매콤', '간단');

-- ── #2 계란 볶음밥 — 이연복의 복주머니 (336s) ────────────────────────────────
INSERT INTO recipe
  (uploader_user_id, title, source, source_url, duration_sec, thumbnail_url,
   kcal, carb_g, protein_g, fat_g, cook_minutes, difficulty, save_count, status)
VALUES
  (NULL, '[이연복] 계란+계란! 초간단 5분 계란 볶음밥!', 'youtube',
   'https://www.youtube.com/watch?v=wVE5Sw61yDE', 336,
   'https://i.ytimg.com/vi/wVE5Sw61yDE/hqdefault.jpg',
   520, 72, 16, 18, 10, 'easy', 63, 'live')
AS new
ON DUPLICATE KEY UPDATE
  title=new.title, duration_sec=new.duration_sec, thumbnail_url=new.thumbnail_url,
  kcal=new.kcal, carb_g=new.carb_g, protein_g=new.protein_g, fat_g=new.fat_g,
  cook_minutes=new.cook_minutes, difficulty=new.difficulty,
  save_count=new.save_count, status=new.status;

SET @rid = (SELECT id FROM recipe WHERE source_url = 'https://www.youtube.com/watch?v=wVE5Sw61yDE');

DELETE FROM recipe_ingredient WHERE recipe_id = @rid;
INSERT INTO recipe_ingredient (recipe_id, name, amount, unit, order_idx) VALUES
  (@rid, '밥', 1, '공기', 1),
  (@rid, '계란', 3, '개', 2),
  (@rid, '대파', 0.5, '대', 3),
  (@rid, '식용유', 3, '큰술', 4),
  (@rid, '간장', 1, '큰술', 5),
  (@rid, '소금', 1, '꼬집', 6);

DELETE FROM recipe_step WHERE recipe_id = @rid;
INSERT INTO recipe_step (recipe_id, order_idx, text) VALUES
  (@rid, 1, '계란을 풀어 소금으로 밑간한다.'),
  (@rid, 2, '달군 팬에 기름을 두르고 계란을 스크램블한다.'),
  (@rid, 3, '밥을 넣고 주걱으로 펴가며 센불에서 볶는다.'),
  (@rid, 4, '팬 가장자리에 간장을 둘러 불향을 입힌다.'),
  (@rid, 5, '대파를 넣고 섞어 마무리한다.');

DELETE FROM recipe_chapter WHERE recipe_id = @rid;
INSERT INTO recipe_chapter (recipe_id, order_idx, start_sec, end_sec, title, thumbnail_url) VALUES
  (@rid, 1, 0, 60, '재료 준비', NULL),
  (@rid, 2, 60, 180, '계란 볶기', NULL),
  (@rid, 3, 180, 300, '밥 볶기', NULL),
  (@rid, 4, 300, 336, '완성', NULL);

DELETE FROM recipe_tag WHERE recipe_id = @rid;
INSERT INTO recipe_tag (recipe_id, tag_id)
SELECT @rid, id FROM tag WHERE name IN ('밥', '간단', '자취');

-- ── #3 중국집 볶음밥 — 끼니해결사 (457s) ─────────────────────────────────────
INSERT INTO recipe
  (uploader_user_id, title, source, source_url, duration_sec, thumbnail_url,
   kcal, carb_g, protein_g, fat_g, cook_minutes, difficulty, save_count, status)
VALUES
  (NULL, '중식 대가에게 배워온 초간단 중국집 볶음밥 만들기 | 계란볶음밥 만들기', 'youtube',
   'https://www.youtube.com/watch?v=KJP5flTPik4', 457,
   'https://i.ytimg.com/vi/KJP5flTPik4/hqdefault.jpg',
   580, 78, 18, 21, 15, 'hard', 28, 'live')
AS new
ON DUPLICATE KEY UPDATE
  title=new.title, duration_sec=new.duration_sec, thumbnail_url=new.thumbnail_url,
  kcal=new.kcal, carb_g=new.carb_g, protein_g=new.protein_g, fat_g=new.fat_g,
  cook_minutes=new.cook_minutes, difficulty=new.difficulty,
  save_count=new.save_count, status=new.status;

SET @rid = (SELECT id FROM recipe WHERE source_url = 'https://www.youtube.com/watch?v=KJP5flTPik4');

DELETE FROM recipe_ingredient WHERE recipe_id = @rid;
INSERT INTO recipe_ingredient (recipe_id, name, amount, unit, order_idx) VALUES
  (@rid, '밥', 1.5, '공기', 1),
  (@rid, '계란', 2, '개', 2),
  (@rid, '대파', 1, '대', 3),
  (@rid, '식용유', 4, '큰술', 4),
  (@rid, '굴소스', 0.5, '큰술', 5),
  (@rid, '소금', 0.5, '작은술', 6);

DELETE FROM recipe_step WHERE recipe_id = @rid;
INSERT INTO recipe_step (recipe_id, order_idx, text) VALUES
  (@rid, 1, '대파를 잘게 썰어 기름에 볶아 파기름을 낸다.'),
  (@rid, 2, '계란물을 부어 반쯤 익을 때까지 젓는다.'),
  (@rid, 3, '밥을 넣고 밥알이 고슬해질 때까지 센불에서 볶는다.'),
  (@rid, 4, '굴소스와 소금으로 간을 맞춘다.'),
  (@rid, 5, '팬을 털어가며 불향을 입혀 마무리한다.');

DELETE FROM recipe_chapter WHERE recipe_id = @rid;
INSERT INTO recipe_chapter (recipe_id, order_idx, start_sec, end_sec, title, thumbnail_url) VALUES
  (@rid, 1, 0, 90, '재료 준비', NULL),
  (@rid, 2, 90, 200, '파기름·계란물', NULL),
  (@rid, 3, 200, 380, '볶기', NULL),
  (@rid, 4, 380, 457, '플레이팅', NULL);

DELETE FROM recipe_tag WHERE recipe_id = @rid;
INSERT INTO recipe_tag (recipe_id, tag_id)
SELECT @rid, id FROM tag WHERE name IN ('밥', '자취');

-- ── #4 김치볶음밥(전자레인지) — 렌지셰프 (250s) ──────────────────────────────
INSERT INTO recipe
  (uploader_user_id, title, source, source_url, duration_sec, thumbnail_url,
   kcal, carb_g, protein_g, fat_g, cook_minutes, difficulty, save_count, status)
VALUES
  (NULL, '전자레인지로 5분! 누구나 쉽게 김치볶음밥 만드는 방법', 'youtube',
   'https://www.youtube.com/watch?v=VYjwOhEjR50', 250,
   'https://i.ytimg.com/vi/VYjwOhEjR50/hqdefault.jpg',
   540, 80, 15, 17, 5, 'easy', 35, 'live')
AS new
ON DUPLICATE KEY UPDATE
  title=new.title, duration_sec=new.duration_sec, thumbnail_url=new.thumbnail_url,
  kcal=new.kcal, carb_g=new.carb_g, protein_g=new.protein_g, fat_g=new.fat_g,
  cook_minutes=new.cook_minutes, difficulty=new.difficulty,
  save_count=new.save_count, status=new.status;

SET @rid = (SELECT id FROM recipe WHERE source_url = 'https://www.youtube.com/watch?v=VYjwOhEjR50');

DELETE FROM recipe_ingredient WHERE recipe_id = @rid;
INSERT INTO recipe_ingredient (recipe_id, name, amount, unit, order_idx) VALUES
  (@rid, '밥', 1, '공기', 1),
  (@rid, '김치', 150, 'g', 2),
  (@rid, '참치캔', 1, '개', 3),
  (@rid, '고추장', 0.5, '큰술', 4),
  (@rid, '참기름', 1, '큰술', 5);

DELETE FROM recipe_step WHERE recipe_id = @rid;
INSERT INTO recipe_step (recipe_id, order_idx, text) VALUES
  (@rid, 1, '김치를 잘게 썰어 내열 용기에 담는다.'),
  (@rid, 2, '기름 뺀 참치와 고추장을 넣고 섞는다.'),
  (@rid, 3, '전자레인지에 2분 돌린 뒤 밥을 넣고 비빈다.'),
  (@rid, 4, '다시 2분 돌리고 참기름을 둘러 마무리한다.');

DELETE FROM recipe_chapter WHERE recipe_id = @rid;
INSERT INTO recipe_chapter (recipe_id, order_idx, start_sec, end_sec, title, thumbnail_url) VALUES
  (@rid, 1, 0, 60, '재료 손질', NULL),
  (@rid, 2, 60, 180, '전자레인지 조리', NULL),
  (@rid, 3, 180, 250, '완성', NULL);

DELETE FROM recipe_tag WHERE recipe_id = @rid;
INSERT INTO recipe_tag (recipe_id, tag_id)
SELECT @rid, id FROM tag WHERE name IN ('밥', '자취', '전자레인지', '매콤');

-- ── #5 간장계란밥(전자레인지) — 10분요리 10m meal (174s) ─────────────────────
INSERT INTO recipe
  (uploader_user_id, title, source, source_url, duration_sec, thumbnail_url,
   kcal, carb_g, protein_g, fat_g, cook_minutes, difficulty, save_count, status)
VALUES
  (NULL, '전자레인지로 만드는 초간단 간장계란밥 :: 가스불 X, 2분 완성!', 'youtube',
   'https://www.youtube.com/watch?v=a8D11umeTJw', 174,
   'https://i.ytimg.com/vi/a8D11umeTJw/hqdefault.jpg',
   450, 65, 14, 13, 5, 'easy', 52, 'live')
AS new
ON DUPLICATE KEY UPDATE
  title=new.title, duration_sec=new.duration_sec, thumbnail_url=new.thumbnail_url,
  kcal=new.kcal, carb_g=new.carb_g, protein_g=new.protein_g, fat_g=new.fat_g,
  cook_minutes=new.cook_minutes, difficulty=new.difficulty,
  save_count=new.save_count, status=new.status;

SET @rid = (SELECT id FROM recipe WHERE source_url = 'https://www.youtube.com/watch?v=a8D11umeTJw');

DELETE FROM recipe_ingredient WHERE recipe_id = @rid;
INSERT INTO recipe_ingredient (recipe_id, name, amount, unit, order_idx) VALUES
  (@rid, '밥', 1, '공기', 1),
  (@rid, '계란', 2, '개', 2),
  (@rid, '간장', 1.5, '큰술', 3),
  (@rid, '참기름', 1, '큰술', 4),
  (@rid, '버터', 10, 'g', 5);

DELETE FROM recipe_step WHERE recipe_id = @rid;
INSERT INTO recipe_step (recipe_id, order_idx, text) VALUES
  (@rid, 1, '내열 그릇에 계란을 풀고 전자레인지에 1분 돌린다.'),
  (@rid, 2, '뜨거운 밥 위에 버터와 계란을 올린다.'),
  (@rid, 3, '간장과 참기름을 두르고 골고루 비빈다.');

DELETE FROM recipe_chapter WHERE recipe_id = @rid;
INSERT INTO recipe_chapter (recipe_id, order_idx, start_sec, end_sec, title, thumbnail_url) VALUES
  (@rid, 1, 0, 50, '재료 준비', NULL),
  (@rid, 2, 50, 130, '전자레인지 조리', NULL),
  (@rid, 3, 130, 174, '비비기·완성', NULL);

DELETE FROM recipe_tag WHERE recipe_id = @rid;
INSERT INTO recipe_tag (recipe_id, tag_id)
SELECT @rid, id FROM tag WHERE name IN ('밥', '자취', '전자레인지', '간단');

-- ── #6 된장찌개 — 요리왕비룡 (497s) ──────────────────────────────────────────
INSERT INTO recipe
  (uploader_user_id, title, source, source_url, duration_sec, thumbnail_url,
   kcal, carb_g, protein_g, fat_g, cook_minutes, difficulty, save_count, status)
VALUES
  (NULL, '된장찌개 이렇게 끓여보세요. 된장만 넣어도 이렇게 해먹으면 정말 맛있어요~!', 'youtube',
   'https://www.youtube.com/watch?v=1Cq894mgoG4', 497,
   'https://i.ytimg.com/vi/1Cq894mgoG4/hqdefault.jpg',
   280, 20, 18, 14, 35, 'medium', 19, 'live')
AS new
ON DUPLICATE KEY UPDATE
  title=new.title, duration_sec=new.duration_sec, thumbnail_url=new.thumbnail_url,
  kcal=new.kcal, carb_g=new.carb_g, protein_g=new.protein_g, fat_g=new.fat_g,
  cook_minutes=new.cook_minutes, difficulty=new.difficulty,
  save_count=new.save_count, status=new.status;

SET @rid = (SELECT id FROM recipe WHERE source_url = 'https://www.youtube.com/watch?v=1Cq894mgoG4');

DELETE FROM recipe_ingredient WHERE recipe_id = @rid;
INSERT INTO recipe_ingredient (recipe_id, name, amount, unit, order_idx) VALUES
  (@rid, '된장', 2, '큰술', 1),
  (@rid, '두부', 0.5, '모', 2),
  (@rid, '애호박', 0.3, '개', 3),
  (@rid, '양파', 0.5, '개', 4),
  (@rid, '청양고추', 1, '개', 5),
  (@rid, '멸치 육수', 600, 'ml', 6);

DELETE FROM recipe_step WHERE recipe_id = @rid;
INSERT INTO recipe_step (recipe_id, order_idx, text) VALUES
  (@rid, 1, '멸치 육수를 끓이고 된장을 체에 걸러 푼다.'),
  (@rid, 2, '양파와 애호박을 넣고 중불에서 10분간 끓인다.'),
  (@rid, 3, '두부와 청양고추를 넣는다.'),
  (@rid, 4, '한소끔 더 끓여 마무리한다.');

DELETE FROM recipe_chapter WHERE recipe_id = @rid;
INSERT INTO recipe_chapter (recipe_id, order_idx, start_sec, end_sec, title, thumbnail_url) VALUES
  (@rid, 1, 0, 80, '재료 손질', NULL),
  (@rid, 2, 80, 200, '육수·된장 풀기', NULL),
  (@rid, 3, 200, 420, '끓이기', NULL),
  (@rid, 4, 420, 497, '완성', NULL);

DELETE FROM recipe_tag WHERE recipe_id = @rid;
INSERT INTO recipe_tag (recipe_id, tag_id)
SELECT @rid, id FROM tag WHERE name IN ('한식', '국물');

-- ── #7 고깃집 된장찌개 — 간편한한끼 (875s) ───────────────────────────────────
INSERT INTO recipe
  (uploader_user_id, title, source, source_url, duration_sec, thumbnail_url,
   kcal, carb_g, protein_g, fat_g, cook_minutes, difficulty, save_count, status)
VALUES
  (NULL, '5분이면 나오는 고깃집 된장찌개 레시피 | 성공 비법 3가지 | 여러분 꼭 따라서만들어 드세요 | 간단 찌개 만들기', 'youtube',
   'https://www.youtube.com/watch?v=I-87IRKqres', 875,
   'https://i.ytimg.com/vi/I-87IRKqres/hqdefault.jpg',
   340, 16, 24, 19, 25, 'medium', 12, 'live')
AS new
ON DUPLICATE KEY UPDATE
  title=new.title, duration_sec=new.duration_sec, thumbnail_url=new.thumbnail_url,
  kcal=new.kcal, carb_g=new.carb_g, protein_g=new.protein_g, fat_g=new.fat_g,
  cook_minutes=new.cook_minutes, difficulty=new.difficulty,
  save_count=new.save_count, status=new.status;

SET @rid = (SELECT id FROM recipe WHERE source_url = 'https://www.youtube.com/watch?v=I-87IRKqres');

DELETE FROM recipe_ingredient WHERE recipe_id = @rid;
INSERT INTO recipe_ingredient (recipe_id, name, amount, unit, order_idx) VALUES
  (@rid, '된장', 2.5, '큰술', 1),
  (@rid, '소고기 차돌박이', 150, 'g', 2),
  (@rid, '두부', 0.5, '모', 3),
  (@rid, '팽이버섯', 0.5, '봉', 4),
  (@rid, '대파', 1, '대', 5),
  (@rid, '고춧가루', 0.5, '큰술', 6),
  (@rid, '쌀뜨물', 700, 'ml', 7);

DELETE FROM recipe_step WHERE recipe_id = @rid;
INSERT INTO recipe_step (recipe_id, order_idx, text) VALUES
  (@rid, 1, '냄비에 차돌박이를 볶아 기름을 낸다.'),
  (@rid, 2, '쌀뜨물을 붓고 된장을 풀어 끓인다.'),
  (@rid, 3, '두부·팽이버섯·대파를 넣는다.'),
  (@rid, 4, '고춧가루를 넣고 5분간 더 끓여 마무리한다.');

DELETE FROM recipe_chapter WHERE recipe_id = @rid;
INSERT INTO recipe_chapter (recipe_id, order_idx, start_sec, end_sec, title, thumbnail_url) VALUES
  (@rid, 1, 0, 120, '재료 손질', NULL),
  (@rid, 2, 120, 300, '성공 비법 3가지', NULL),
  (@rid, 3, 300, 700, '끓이기', NULL),
  (@rid, 4, 700, 875, '완성·시식', NULL);

DELETE FROM recipe_tag WHERE recipe_id = @rid;
INSERT INTO recipe_tag (recipe_id, tag_id)
SELECT @rid, id FROM tag WHERE name IN ('한식', '국물', '고기');

-- ── #8 제육볶음 — SBS Entertainment(백종원의 골목식당) (131s) ────────────────
INSERT INTO recipe
  (uploader_user_id, title, source, source_url, duration_sec, thumbnail_url,
   kcal, carb_g, protein_g, fat_g, cook_minutes, difficulty, save_count, status)
VALUES
  (NULL, '[백''s Tip] 백종원, ''제육볶음'' 요리 꿀팁 大 공개! @백종원의 골목식당 92회 20191113', 'youtube',
   'https://www.youtube.com/watch?v=Ua3A1wMb2U8', 131,
   'https://i.ytimg.com/vi/Ua3A1wMb2U8/hqdefault.jpg',
   620, 35, 38, 36, 30, 'medium', 71, 'live')
AS new
ON DUPLICATE KEY UPDATE
  title=new.title, duration_sec=new.duration_sec, thumbnail_url=new.thumbnail_url,
  kcal=new.kcal, carb_g=new.carb_g, protein_g=new.protein_g, fat_g=new.fat_g,
  cook_minutes=new.cook_minutes, difficulty=new.difficulty,
  save_count=new.save_count, status=new.status;

SET @rid = (SELECT id FROM recipe WHERE source_url = 'https://www.youtube.com/watch?v=Ua3A1wMb2U8');

DELETE FROM recipe_ingredient WHERE recipe_id = @rid;
INSERT INTO recipe_ingredient (recipe_id, name, amount, unit, order_idx) VALUES
  (@rid, '돼지고기 앞다리살', 400, 'g', 1),
  (@rid, '양파', 1, '개', 2),
  (@rid, '대파', 1, '대', 3),
  (@rid, '고추장', 2, '큰술', 4),
  (@rid, '고춧가루', 2, '큰술', 5),
  (@rid, '간장', 2, '큰술', 6),
  (@rid, '설탕', 1.5, '큰술', 7);

DELETE FROM recipe_step WHERE recipe_id = @rid;
INSERT INTO recipe_step (recipe_id, order_idx, text) VALUES
  (@rid, 1, '고추장·고춧가루·간장·설탕을 섞어 양념장을 만든다.'),
  (@rid, 2, '돼지고기에 양념장을 버무려 10분간 재운다.'),
  (@rid, 3, '센불에 고기를 볶다가 양파를 넣는다.'),
  (@rid, 4, '대파를 넣고 불향을 입히며 마저 볶아 마무리한다.');

DELETE FROM recipe_chapter WHERE recipe_id = @rid;
INSERT INTO recipe_chapter (recipe_id, order_idx, start_sec, end_sec, title, thumbnail_url) VALUES
  (@rid, 1, 0, 40, '양념 비법', NULL),
  (@rid, 2, 40, 100, '볶기', NULL),
  (@rid, 3, 100, 131, '완성', NULL);

DELETE FROM recipe_tag WHERE recipe_id = @rid;
INSERT INTO recipe_tag (recipe_id, tag_id)
SELECT @rid, id FROM tag WHERE name IN ('한식', '고기', '매콤', '야식');

-- ── #9 비빔국수 — 이연복의 복주머니 (491s) ───────────────────────────────────
INSERT INTO recipe
  (uploader_user_id, title, source, source_url, duration_sec, thumbnail_url,
   kcal, carb_g, protein_g, fat_g, cook_minutes, difficulty, save_count, status)
VALUES
  (NULL, '[이연복] 비빔국수에 이걸? 풍미를 살리는 비빔국수 비법 공개!', 'youtube',
   'https://www.youtube.com/watch?v=JALXIHKui7U', 491,
   'https://i.ytimg.com/vi/JALXIHKui7U/hqdefault.jpg',
   510, 88, 14, 10, 15, 'easy', 24, 'live')
AS new
ON DUPLICATE KEY UPDATE
  title=new.title, duration_sec=new.duration_sec, thumbnail_url=new.thumbnail_url,
  kcal=new.kcal, carb_g=new.carb_g, protein_g=new.protein_g, fat_g=new.fat_g,
  cook_minutes=new.cook_minutes, difficulty=new.difficulty,
  save_count=new.save_count, status=new.status;

SET @rid = (SELECT id FROM recipe WHERE source_url = 'https://www.youtube.com/watch?v=JALXIHKui7U');

DELETE FROM recipe_ingredient WHERE recipe_id = @rid;
INSERT INTO recipe_ingredient (recipe_id, name, amount, unit, order_idx) VALUES
  (@rid, '소면', 150, 'g', 1),
  (@rid, '고추장', 1.5, '큰술', 2),
  (@rid, '식초', 1.5, '큰술', 3),
  (@rid, '설탕', 1, '큰술', 4),
  (@rid, '참기름', 1, '큰술', 5),
  (@rid, '오이', 0.5, '개', 6),
  (@rid, '삶은 계란', 1, '개', 7);

DELETE FROM recipe_step WHERE recipe_id = @rid;
INSERT INTO recipe_step (recipe_id, order_idx, text) VALUES
  (@rid, 1, '고추장·식초·설탕·참기름을 섞어 양념장을 만든다.'),
  (@rid, 2, '소면을 3분간 삶아 찬물에 비벼 헹군다.'),
  (@rid, 3, '물기를 뺀 면에 양념장을 넣고 비빈다.'),
  (@rid, 4, '오이채와 삶은 계란을 올려 마무리한다.');

DELETE FROM recipe_chapter WHERE recipe_id = @rid;
INSERT INTO recipe_chapter (recipe_id, order_idx, start_sec, end_sec, title, thumbnail_url) VALUES
  (@rid, 1, 0, 90, '양념장 만들기', NULL),
  (@rid, 2, 90, 250, '면 삶기', NULL),
  (@rid, 3, 250, 420, '비비기', NULL),
  (@rid, 4, 420, 491, '완성', NULL);

DELETE FROM recipe_tag WHERE recipe_id = @rid;
INSERT INTO recipe_tag (recipe_id, tag_id)
SELECT @rid, id FROM tag WHERE name IN ('면', '간단', '매콤', '야식');

COMMIT;
