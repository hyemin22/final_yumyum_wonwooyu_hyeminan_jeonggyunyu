-- ============================================================================
-- dev 전용 데모 유저 + 활동 + 통계 시드 — 멱등(재실행 안전)
--
-- * 주입 경로: compose initdb(04-seed-demo.sql, 신규 볼륨) + ./dev seed(기존 볼륨)
-- * 선행 의존: seed-dev.sql(레시피)·seed-foods.sql(음식) 먼저 적재돼 있어야 함
--   (saved_recipe/chat은 recipe.source_url, meal_food_item은 food.food_code 참조).
--
-- 멱등 전략 — 수렴형(재실행 시 같은 결과로 수렴):
--   1) 예약 고ID 범위(유저 90001~90003)로 자생 dev 유저(낮은 id)와 충돌/오삭제 차단.
--   2) DELETE FROM users WHERE id IN (...) → FK ON DELETE CASCADE로 그 유저의
--      auth_identity/meal_entry(→meal_food_item·story_meal)/story/chat_session(→chat_message)/
--      daily_summary/insight/saved_recipe/refresh_token 전부 정리. 이후 INSERT는 빈 공간이라
--      ON DUPLICATE 불필요(평범한 INSERT). 데모 유저가 올린 내영상 레시피만 uploader=NULL로
--      보존되므로(recipe.uploader ON DELETE SET NULL) 아래에서 source_url 키로 ODKU 재연결.
--
-- 테스트 계정(공유 비밀번호: nyamnyam1234):
--   demo@nyam.test  (90001) 리치/온보딩완료 — 60일치 식사·6개월 통계·스토리·저장·챗봇·내영상
--   fresh@nyam.test (90002) 신규/미온보딩 — 닉네임만, 온보딩 플로우 검증용
--   empty@nyam.test (90003) 온보딩완료·활동0 — 빈 상태 화면 검증용
--
-- 통계(시드만+API 검증): daily_summary는 ① 실식사 집계(최근 60일) + ② 재귀 CTE 합성(그 이전
--   ~6개월차)로 일/주/월 요약·6개월 추이를 채운다. Top5/식사시간대는 meal_entry(done)+
--   meal_food_item(food_id) 실집계라 현재월·이전월(60일 창)만 풍부, 그 이전 월은 요약/추이만.
--   balance_score는 탄·단·지 비율이 목표(50/25/25)에 맞는 정도(0~100), 총 칼로리와 무관.
-- ============================================================================

SET NAMES utf8mb4;
START TRANSACTION;

-- '오늘' 기준: FE는 브라우저 로컬(KST) 날짜로 today를 계산(useHome.ts·capture/api.ts)하는데,
-- DB 컨테이너는 UTC라 @td를 쓰면 KST 00~09시 구간에 하루 어긋나 홈 '오늘'이 빈다.
-- UTC_TIMESTAMP()+9h로 KST 오늘을 고정해 FE와 일치시킨다(eaten_at은 naive 벽시계로 저장 round-trip).
SET @td := DATE(UTC_TIMESTAMP() + INTERVAL 9 HOUR);

-- ── 0. 데모 유저 정리(캐스케이드) ─────────────────────────────────────────────
DELETE FROM users WHERE id IN (90001, 90002, 90003);

-- ── 1. 유저 ──────────────────────────────────────────────────────────────────
INSERT INTO users
  (id, nickname, avatar_url, height_cm, weight_kg, target_weight_kg,
   target_kcal, macro_carb_pct, macro_protein_pct, macro_fat_pct, is_onboarded)
VALUES
  (90001, '냠냠러', 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=640&q=80&fit=crop&auto=format',
   175, 72, 68, 2000, 50, 25, 25, TRUE),
  (90002, '새내기', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, FALSE),
  (90003, '빈접시', 'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=640&q=80&fit=crop&auto=format',
   162, 55, 52, 1600, 45, 30, 25, TRUE);

-- ── 2. 인증(이메일 + 공유 BCrypt 해시: nyamnyam1234) ──────────────────────────
INSERT INTO auth_identity (user_id, provider, email, password_hash) VALUES
  (90001, 'email', 'demo@nyam.test',  '$2y$10$w9JRFTdwyN..2./XHXTZ4udCX14NCKZ3dhungyJCRXaBH8zXrfS0O'),
  (90002, 'email', 'fresh@nyam.test', '$2y$10$w9JRFTdwyN..2./XHXTZ4udCX14NCKZ3dhungyJCRXaBH8zXrfS0O'),
  (90003, 'email', 'empty@nyam.test', '$2y$10$w9JRFTdwyN..2./XHXTZ4udCX14NCKZ3dhungyJCRXaBH8zXrfS0O');

-- ════════════════════════════════════════════════════════════════════════════
-- 리치 유저(90001) 활동 데이터
-- ════════════════════════════════════════════════════════════════════════════

-- ── 3. 식사 골격: 최근 60일, status='done', @td 상대 ────────────────────
--   id = 910000 + n*10 + slot_idx (n=며칠전 0..59, slot_idx 아침1/점심2/저녁3/간식4)
--   kcal/macro는 0으로 넣고 항목 합으로 UPDATE(아래) → 정합 보장.
--   갭: 매주 1일(n%7=6) 미기록 · 간식은 n%2=0일만 · 저녁 가끔 미기록(n%11=5) ·
--       저녁 가끔 새벽 1시(n%9=4)로 meal-times의 '<05:00' 보정 로직 검증.
INSERT INTO meal_entry
  (id, user_id, eaten_at, slot, slot_label, photo_url, status, kcal, carb_g, protein_g, fat_g)
WITH RECURSIVE
  nums(n) AS (SELECT 0 UNION ALL SELECT n + 1 FROM nums WHERE n < 59),
  slotdef(slot, slot_idx, base_hour, base_min) AS (
    SELECT 'breakfast', 1, 8, 0
    UNION ALL SELECT 'lunch', 2, 12, 15
    UNION ALL SELECT 'dinner', 3, 19, 0
    UNION ALL SELECT 'snack', 4, 16, 0
  )
SELECT
  910000 + n * 10 + slot_idx,
  90001,
  TIMESTAMP(
    DATE_SUB(@td, INTERVAL n DAY),
    MAKETIME(
      CASE WHEN slot = 'dinner' AND n % 9 = 4 THEN 1 ELSE base_hour END,
      base_min + (n * 7) % 30,
      0
    )
  ),
  slot,
  NULL,
  -- 슬롯별 실음식 사진 3장 풀 회전(n % 3). 출처: Wikimedia Commons(960px 썸네일·핫링크 가능).
  -- 아침=계란·빵·오트밀 / 점심=닭가슴살밥·구운닭·군고구마 / 저녁=연어·두부조림·비빔밥 / 간식=바나나·요거트·아몬드
  CASE slot
    WHEN 'breakfast' THEN ELT((n % 3) + 1,
      'https://upload.wikimedia.org/wikipedia/commons/thumb/2/21/Scrambled_eggs.jpg/960px-Scrambled_eggs.jpg',
      'https://upload.wikimedia.org/wikipedia/commons/thumb/5/5b/Bread_and_Egg_Poach_Breakfast.jpg/960px-Bread_and_Egg_Poach_Breakfast.jpg',
      'https://upload.wikimedia.org/wikipedia/commons/thumb/1/1f/Banana_Oatmeal_Breakfast_Bowl_%2844302857265%29.jpg/960px-Banana_Oatmeal_Breakfast_Bowl_%2844302857265%29.jpg')
    WHEN 'lunch' THEN ELT((n % 3) + 1,
      'https://upload.wikimedia.org/wikipedia/commons/thumb/b/b0/Matsuya_Foods_Chicken_breast_tartar_steak_set_meal.jpg/960px-Matsuya_Foods_Chicken_breast_tartar_steak_set_meal.jpg',
      'https://upload.wikimedia.org/wikipedia/commons/thumb/2/21/Grilled_chicken.jpg/960px-Grilled_chicken.jpg',
      'https://upload.wikimedia.org/wikipedia/commons/thumb/a/ab/Gungoguma_%28roasted_sweet_potatoes%29.jpg/960px-Gungoguma_%28roasted_sweet_potatoes%29.jpg')
    WHEN 'dinner' THEN ELT((n % 3) + 1,
      'https://upload.wikimedia.org/wikipedia/commons/thumb/f/f1/Grilled_plated_salmon_fillet.jpg/960px-Grilled_plated_salmon_fillet.jpg',
      'https://upload.wikimedia.org/wikipedia/commons/8/8c/Dubu-jorim.jpg',
      'https://upload.wikimedia.org/wikipedia/commons/thumb/5/51/Korean.food-Bibimbap-01.jpg/960px-Korean.food-Bibimbap-01.jpg')
    WHEN 'snack' THEN ELT((n % 3) + 1,
      'https://upload.wikimedia.org/wikipedia/commons/thumb/7/78/Banana-Sitia-Crete.jpg/960px-Banana-Sitia-Crete.jpg',
      'https://upload.wikimedia.org/wikipedia/commons/thumb/0/05/Yogurt.jpg/960px-Yogurt.jpg',
      'https://upload.wikimedia.org/wikipedia/commons/thumb/3/3e/Almonds_in_a_bowl.jpg/960px-Almonds_in_a_bowl.jpg')
  END,
  'done',
  0, 0, 0, 0
FROM nums
CROSS JOIN slotdef
WHERE n % 7 <> 6
  AND NOT (slot_idx = 4 AND n % 2 <> 0)
  AND NOT (slot_idx = 3 AND n % 11 = 5);

-- ── 4. 끼니 항목(food_id 연결): 슬롯별 구성, 빈도 차등으로 Top5 변별 ──────────
--   각 끼니 = 항상 항목(parity=-1) + 짝/홀수일 항목(parity=n%2) → 끼당 2항목.
--   항상 항목(계란/백미밥/현미밥/바나나)이 최빈 → Top5 상위. is_ai_estimated=0(검색추가).
INSERT INTO meal_food_item
  (meal_entry_id, food_id, name, grams, kcal, carb_g, protein_g, fat_g, is_ai_estimated)
SELECT
  m.id, f.id, f.name, comp.grams,
  ROUND(f.kcal * comp.grams / 100),
  ROUND(f.carb_g * comp.grams / 100, 1),
  ROUND(f.protein_g * comp.grams / 100, 1),
  ROUND(f.fat_g * comp.grams / 100, 1),
  0
FROM meal_entry m
JOIN (
            SELECT 'breakfast' AS slot, 'DEV-0013' AS food_code, 120 AS grams, -1 AS parity
  UNION ALL SELECT 'breakfast', 'DEV-0006', 90, 0
  UNION ALL SELECT 'breakfast', 'DEV-0005', 70, 1
  UNION ALL SELECT 'lunch',     'DEV-0002', 260, -1
  UNION ALL SELECT 'lunch',     'DEV-0009', 200, 0
  UNION ALL SELECT 'lunch',     'DEV-0003', 220, 1
  UNION ALL SELECT 'dinner',    'DEV-0001', 260, -1
  UNION ALL SELECT 'dinner',    'DEV-0014', 160, 0
  UNION ALL SELECT 'dinner',    'DEV-0016', 200, 1
  UNION ALL SELECT 'snack',     'DEV-0026', 140, -1
  UNION ALL SELECT 'snack',     'DEV-0031', 150, 0
  UNION ALL SELECT 'snack',     'DEV-0039', 30, 1
) comp
  ON comp.slot = m.slot
 AND (comp.parity = -1 OR comp.parity = ((m.id - 910000) DIV 10) % 2)
JOIN food f ON f.food_code = comp.food_code
WHERE m.user_id = 90001 AND m.id BETWEEN 910000 AND 919999;

-- ── 4-1. 오늘 끼니에 AI 추정 항목(food_id=NULL) 혼합 — 캡처/끼니결과 화면 검증 ──
--   대상 끼니는 끼니 id 리터럴이 아니라 slot+오늘(DATE(eaten_at)=@td)로 유도한다
--   (id 생성식·갭 규칙 변경에 무관·끼니 없으면 0행 graceful). 갭상 오늘 점심/저녁은 항상 존재.
INSERT INTO meal_food_item
  (meal_entry_id, food_id, name, grams, kcal, carb_g, protein_g, fat_g, is_ai_estimated)
SELECT m.id, NULL, ai.name, ai.grams, ai.kcal, ai.carb_g, ai.protein_g, ai.fat_g, 1
FROM meal_entry m
JOIN (
            SELECT 'lunch'  AS slot, '배추김치 (AI 추정)' AS name, 50 AS grams, 16 AS kcal, 3.0 AS carb_g, 0.8 AS protein_g, 0.3 AS fat_g
  UNION ALL SELECT 'dinner', '된장국 (AI 추정)',           200,       70,        6.0,         4.5,            3.0
) ai ON ai.slot = m.slot
WHERE m.user_id = 90001 AND DATE(m.eaten_at) = @td;

-- ── 4-2. 끼니 합계 = 항목 합으로 갱신(정합) ───────────────────────────────────
UPDATE meal_entry me
SET kcal      = (SELECT COALESCE(ROUND(SUM(kcal)), 0)      FROM meal_food_item WHERE meal_entry_id = me.id),
    carb_g    = (SELECT COALESCE(ROUND(SUM(carb_g), 1), 0)    FROM meal_food_item WHERE meal_entry_id = me.id),
    protein_g = (SELECT COALESCE(ROUND(SUM(protein_g), 1), 0) FROM meal_food_item WHERE meal_entry_id = me.id),
    fat_g     = (SELECT COALESCE(ROUND(SUM(fat_g), 1), 0)     FROM meal_food_item WHERE meal_entry_id = me.id)
WHERE me.user_id = 90001 AND me.id BETWEEN 910000 AND 919999;

-- ── 5. daily_summary ① 실식사 집계(최근 60일) ────────────────────────────────
--   유저 삭제로 비워진 상태라 평범한 INSERT(ODKU 불필요).
--   balance_score: 탄·단·지 비율이 목표(50/25/25)에 얼마나 맞는지 (총 칼로리와 무관).
INSERT INTO daily_summary (user_id, day, kcal_total, carb_g, protein_g, fat_g, balance_score)
SELECT
  90001,
  d,
  kcal_total,
  carb_g,
  protein_g,
  fat_g,
  GREATEST(0, LEAST(100, ROUND(
    (100.0/3) * GREATEST(0, 1 - ABS(carb_pct  - 50) / 25.0) +
    (100.0/3) * GREATEST(0, 1 - ABS(prot_pct  - 25) / 25.0) +
    (100.0/3) * GREATEST(0, 1 - ABS(fat_pct   - 25) / 25.0)
  )))
FROM (
  SELECT
    DATE(eaten_at)              AS d,
    SUM(kcal)                   AS kcal_total,
    ROUND(SUM(carb_g),    1)    AS carb_g,
    ROUND(SUM(protein_g), 1)    AS protein_g,
    ROUND(SUM(fat_g),     1)    AS fat_g,
    IF(SUM(carb_g)*4 + SUM(protein_g)*4 + SUM(fat_g)*9 = 0, 0,
       SUM(carb_g)*4    / (SUM(carb_g)*4 + SUM(protein_g)*4 + SUM(fat_g)*9) * 100) AS carb_pct,
    IF(SUM(carb_g)*4 + SUM(protein_g)*4 + SUM(fat_g)*9 = 0, 0,
       SUM(protein_g)*4 / (SUM(carb_g)*4 + SUM(protein_g)*4 + SUM(fat_g)*9) * 100) AS prot_pct,
    IF(SUM(carb_g)*4 + SUM(protein_g)*4 + SUM(fat_g)*9 = 0, 0,
       SUM(fat_g)*9     / (SUM(carb_g)*4 + SUM(protein_g)*4 + SUM(fat_g)*9) * 100) AS fat_pct
  FROM meal_entry
  WHERE user_id = 90001 AND status = 'done'
  GROUP BY DATE(eaten_at)
) AS daily;

-- ── 5-1. daily_summary ② 합성(61~184일전 = 3~6개월차) ────────────────────────
--   실식사 창(0~59일)과 날짜가 겹치지 않아 충돌 없음 → 평범한 INSERT.
--   kcal는 n으로 결정적 변동(1550~2149). 매크로 비율은 kcal와 별개로 n 기반 변동해
--   균형 점수가 칼로리 달성률과 다른 궤적을 그리도록 설계.
INSERT INTO daily_summary (user_id, day, kcal_total, carb_g, protein_g, fat_g, balance_score)
WITH RECURSIVE
  nums(n) AS (SELECT 60 UNION ALL SELECT n + 1 FROM nums WHERE n < 184),
  gen AS (
    SELECT
      DATE_SUB(@td, INTERVAL n DAY) AS d,
      (1550 + (n * 53) % 600)       AS k,         -- kcal: 1550~2149 결정적 변동
      (40  + (n * 17) % 21)         AS carb_pct,  -- 탄수 macroKcal 비율: 40~60%
      (15  + (n * 11) % 21)         AS prot_pct   -- 단백 macroKcal 비율: 15~35%
    FROM nums
    WHERE n % 7 <> 6 AND (n % 13) <> 3
  )
SELECT
  90001, d, k,
  ROUND(k * carb_pct / 400.0,                  1),  -- carb_g   (carb_pct% of kcal, /4 kcal/g)
  ROUND(k * prot_pct / 400.0,                  1),  -- protein_g
  ROUND(k * (100 - carb_pct - prot_pct) / 900.0, 1),  -- fat_g  (/9 kcal/g)
  -- 매크로 분포 점수: 목표 50/25/25 대비 편차 (칼로리 총량과 무관)
  GREATEST(0, LEAST(100, ROUND(
    (100.0/3) * GREATEST(0, 1 - ABS(carb_pct                   - 50) / 25.0) +
    (100.0/3) * GREATEST(0, 1 - ABS(prot_pct                   - 25) / 25.0) +
    (100.0/3) * GREATEST(0, 1 - ABS((100 - carb_pct - prot_pct) - 25) / 25.0)
  )))
FROM gen;

-- ── 6. 스토리(오늘 1 + 주간 1) + 포함 끼니 ────────────────────────────────────
INSERT INTO story (id, user_id, kind, story_date, total_kcal, carb_g, protein_g, fat_g)
SELECT 920001, 90001, 'today', @td,
       COALESCE(SUM(kcal), 0), COALESCE(ROUND(SUM(carb_g), 1), 0),
       COALESCE(ROUND(SUM(protein_g), 1), 0), COALESCE(ROUND(SUM(fat_g), 1), 0)
FROM meal_entry
WHERE user_id = 90001 AND DATE(eaten_at) = @td;

INSERT INTO story_meal (story_id, meal_entry_id, order_idx)
SELECT 920001, id, ROW_NUMBER() OVER (ORDER BY eaten_at)
FROM meal_entry
WHERE user_id = 90001 AND DATE(eaten_at) = @td;

INSERT INTO story (id, user_id, kind, story_date, total_kcal, carb_g, protein_g, fat_g)
SELECT 920002, 90001, 'weekly',
       DATE_SUB(@td, INTERVAL WEEKDAY(@td) DAY),
       COALESCE(SUM(kcal), 0), COALESCE(ROUND(SUM(carb_g), 1), 0),
       COALESCE(ROUND(SUM(protein_g), 1), 0), COALESCE(ROUND(SUM(fat_g), 1), 0)
FROM meal_entry
WHERE user_id = 90001 AND slot = 'dinner'
  AND eaten_at >= DATE_SUB(@td, INTERVAL 7 DAY);

INSERT INTO story_meal (story_id, meal_entry_id, order_idx)
SELECT 920002, id, ROW_NUMBER() OVER (ORDER BY eaten_at)
FROM meal_entry
WHERE user_id = 90001 AND slot = 'dinner'
  AND eaten_at >= DATE_SUB(@td, INTERVAL 7 DAY);

-- ── 7. 저장한 레시피(seed-dev 레시피 4개, 정렬용 saved_at 변동) ────────────────
INSERT IGNORE INTO saved_recipe (user_id, recipe_id, saved_at)
SELECT 90001, id,
  CASE source_url
    WHEN 'https://www.youtube.com/watch?v=DnQ09ZZCjCs' THEN DATE_SUB(NOW(), INTERVAL 1 DAY)
    WHEN 'https://www.youtube.com/watch?v=Ua3A1wMb2U8' THEN DATE_SUB(NOW(), INTERVAL 3 DAY)
    WHEN 'https://www.youtube.com/watch?v=JALXIHKui7U' THEN DATE_SUB(NOW(), INTERVAL 5 DAY)
    WHEN 'https://www.youtube.com/watch?v=wVE5Sw61yDE' THEN DATE_SUB(NOW(), INTERVAL 9 DAY)
  END
FROM recipe
WHERE source_url IN (
  'https://www.youtube.com/watch?v=DnQ09ZZCjCs',
  'https://www.youtube.com/watch?v=Ua3A1wMb2U8',
  'https://www.youtube.com/watch?v=JALXIHKui7U',
  'https://www.youtube.com/watch?v=wVE5Sw61yDE'
);

-- ── 8. 챗봇 세션 + 메시지(김치찌개 레시피, 페이지네이션 검증용 10개) ──────────
INSERT INTO chat_session (id, user_id, recipe_id, created_at)
SELECT 930001, 90001, id, DATE_SUB(NOW(), INTERVAL 2 DAY)
FROM recipe WHERE source_url = 'https://www.youtube.com/watch?v=DnQ09ZZCjCs';

INSERT INTO chat_message (session_id, role, content, created_at) VALUES
  (930001, 'user',      '김치찌개에 돼지고기 대신 참치를 넣어도 되나요?',            DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 1 MINUTE),
  (930001, 'assistant', '네, 참치캔으로도 충분히 맛있어요. 기름을 살짝 빼고 끓는 단계에서 넣으면 비린내가 덜합니다.', DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 2 MINUTE),
  (930001, 'user',      '신김치가 아니라 그냥 김치인데 괜찮을까요?',                  DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 3 MINUTE),
  (930001, 'assistant', '덜 익은 김치면 식초 한 작은술이나 설탕을 조금 넣어 감칠맛을 보충해 보세요.', DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 4 MINUTE),
  (930001, 'user',      '칼로리를 더 줄이고 싶어요.',                                DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 5 MINUTE),
  (930001, 'assistant', '돼지고기를 앞다리살 대신 닭가슴살로 바꾸고 기름을 줄이면 100kcal 이상 절감됩니다.', DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 6 MINUTE),
  (930001, 'user',      '두부는 언제 넣는 게 좋아요?',                               DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 7 MINUTE),
  (930001, 'assistant', '두부는 마지막 5분에 넣어야 부서지지 않고 모양이 살아 있어요.', DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 8 MINUTE),
  (930001, 'user',      '2인분으로 양을 늘리려면요?',                               DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 9 MINUTE),
  (930001, 'assistant', '재료를 모두 2배로 하되 물은 1.8배만 넣어야 간이 싱거워지지 않습니다.', DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 10 MINUTE);

-- ── 9. AI 인사이트(daily/weekly/monthly) ──────────────────────────────────────
-- content는 InsightService가 읽는 JSON 포맷이다. daily·monthly는 {"insight":...},
-- weekly는 추천탭 키워드를 함께 들고 있어 {"insight":...,"keywords":[...]}이다.
INSERT INTO insight (user_id, scope, content) VALUES
  (90001, 'daily',   '{"insight":"오늘은 단백질 섭취가 목표를 잘 채웠어요. 저녁엔 탄수화물을 조금 줄여보세요."}'),
  (90001, 'weekly',  '{"insight":"이번 주 평균 칼로리가 목표 범위(약 2000kcal) 안에 안정적으로 들어왔습니다. 주말 야식만 주의해요.","keywords":["고단백","저당","두부요리"]}'),
  (90001, 'monthly', '{"insight":"이번 달 기록률이 70%를 넘었어요. 꾸준함이 가장 큰 무기입니다!"}');

-- ════════════════════════════════════════════════════════════════════════════
-- 내영상(가져온 레시피): 데모 유저 소유 · 상태 다양(live×3/review/processing/failed)
--   live: seed-dev의 실레시피 3개(중국집볶음밥·김치볶음밥·된장찌개)를 uploader=90001로
--         재연결(UPDATE). 유저 DELETE시 SET NULL → 재실행 UPDATE로 수렴(멱등).
--         seed-dev ODKU가 uploader_user_id를 건드리지 않아 재주입에도 귀속 보존.
--   가짜 live DEMOLIVE0001: 유저 DELETE→SET NULL 잔존을 명시 DELETE로 제거(CASCADE).
--   review·processing·failed: 상태 UI 검증용 픽스처 유지.
-- ════════════════════════════════════════════════════════════════════════════

-- (a) 가짜 live 명시 삭제(유저 DELETE SET NULL 잔존 방지) — 자식 CASCADE
DELETE FROM recipe WHERE source_url = 'https://www.youtube.com/watch?v=DEMOLIVE0001';

-- (b) 실레시피 3개를 데모 소유 live 내영상으로 재연결(저장 4개와 비중복)
UPDATE recipe SET uploader_user_id = 90001
WHERE source_url IN (
  'https://www.youtube.com/watch?v=KJP5flTPik4',  -- 중국집 볶음밥
  'https://www.youtube.com/watch?v=VYjwOhEjR50',  -- 김치볶음밥(전자레인지)
  'https://www.youtube.com/watch?v=1Cq894mgoG4'   -- 된장찌개
);

-- (c) review(검토 대기) — review 썸네일: picsum → Wikimedia Commons 두부조림 실사진
INSERT INTO recipe
  (uploader_user_id, title, source, source_url, duration_sec, thumbnail_url,
   kcal, carb_g, protein_g, fat_g, cook_minutes, difficulty, save_count, status)
VALUES
  (90001, '두부 스테이크 (검토 대기)', 'youtube',
   'https://www.youtube.com/watch?v=DEMOREVIEW01', 420,
   'https://upload.wikimedia.org/wikipedia/commons/7/7b/Korean_cuisine-Dubu_jorim-01.jpg',
   300, 18, 22, 16, 20, 'medium', 0, 'review')
AS new
ON DUPLICATE KEY UPDATE
  uploader_user_id = new.uploader_user_id, title = new.title, duration_sec = new.duration_sec,
  thumbnail_url = new.thumbnail_url, kcal = new.kcal, carb_g = new.carb_g, protein_g = new.protein_g,
  fat_g = new.fat_g, cook_minutes = new.cook_minutes, difficulty = new.difficulty,
  save_count = new.save_count, status = new.status;

SET @rid_review = (SELECT id FROM recipe WHERE source_url = 'https://www.youtube.com/watch?v=DEMOREVIEW01');

DELETE FROM recipe_ingredient WHERE recipe_id = @rid_review;
INSERT INTO recipe_ingredient (recipe_id, name, amount, unit, order_idx) VALUES
  (@rid_review, '두부', 1, '모', 1),
  (@rid_review, '소금', 1, '꼬집', 2),
  (@rid_review, '올리브유', 1, '큰술', 3),
  (@rid_review, '간장', 1, '큰술', 4);

DELETE FROM recipe_step WHERE recipe_id = @rid_review;
INSERT INTO recipe_step (recipe_id, order_idx, text) VALUES
  (@rid_review, 1, '두부의 물기를 키친타월로 제거한다.'),
  (@rid_review, 2, '소금으로 밑간하고 노릇하게 굽는다.'),
  (@rid_review, 3, '간장을 둘러 풍미를 더해 마무리한다.');

DELETE FROM recipe_chapter WHERE recipe_id = @rid_review;
DELETE FROM recipe_tag WHERE recipe_id = @rid_review;
INSERT INTO recipe_tag (recipe_id, tag_id)
SELECT @rid_review, id FROM tag WHERE name IN ('한식', '간단');

-- (d) processing(분석 중) — 메타 NULL
INSERT INTO recipe
  (uploader_user_id, title, source, source_url, duration_sec, thumbnail_url,
   kcal, carb_g, protein_g, fat_g, cook_minutes, difficulty, save_count, status)
VALUES
  (90001, '분석 중인 영상', 'youtube',
   'https://www.youtube.com/watch?v=DEMOPROC0001', NULL, NULL,
   NULL, NULL, NULL, NULL, NULL, NULL, 0, 'processing')
AS new
ON DUPLICATE KEY UPDATE
  uploader_user_id = new.uploader_user_id, title = new.title, status = new.status;

-- (e) failed(분석 실패) — 메타 NULL
INSERT INTO recipe
  (uploader_user_id, title, source, source_url, duration_sec, thumbnail_url,
   kcal, carb_g, protein_g, fat_g, cook_minutes, difficulty, save_count, status)
VALUES
  (90001, '분석 실패한 영상', 'youtube',
   'https://www.youtube.com/watch?v=DEMOFAIL0001', NULL, NULL,
   NULL, NULL, NULL, NULL, NULL, NULL, 0, 'failed')
AS new
ON DUPLICATE KEY UPDATE
  uploader_user_id = new.uploader_user_id, title = new.title, status = new.status;

COMMIT;
