-- 냠냠 DDL (ERD v6.6 기반)
-- PK: BIGINT AUTO_INCREMENT, 문자셋 utf8mb4
--
-- v6 → v6.1
--  + food 신설 (식약처 식품영양성분DB 적재)
--  ~ meal_food_item: food_id(FK→food), grams 추가
--  ~ story: status 추가
--  ~ auth_identity: UNIQUE(provider, email) 추가
--
-- v6.1 → v6.2
--  ~ URL 컬럼 전체: VARCHAR(500) → VARCHAR(2000)
--  ~ recipe.source_url UNIQUE: prefix 768자
--  ~ auth_identity.uk_provider_uid: UNIQUE(provider_uid) → UNIQUE(provider, provider_uid)
--  ~ meal_food_item: is_ai_estimated 추가
--
-- v6.2 → v6.3
--  ~ food: serving_g 삭제
--  ~ food: source 추가 VARCHAR(20) DEFAULT 'normal'
--
-- v6.3 → v6.4
--  ~ food: base_amount_g 삭제 (전체 데이터 100g/ml 기준 통일 확인)
--  ~ recipe: uploader_user_id NULL 허용 + ON DELETE SET NULL
--  ~ meal_food_item: ON DELETE CASCADE 추가
--  ~ recipe 자식 테이블: ON DELETE CASCADE 추가
--  ~ chat_message: ON DELETE CASCADE 추가
--
-- v6.4 → v6.5
--  ~ auth_identity, meal_entry, story, chat_session, daily_summary,
--    insight: user_id FK에 ON DELETE CASCADE 추가 (탈퇴 30일 후 하드 삭제 배치 대비 —
--    account_deletion_decisions.md 결정2 정책과 정합. 운영 데이터 적재 전 정정)
--
-- v6.5 → v6.6
--  ~ chat_session.recipe_id: ON DELETE CASCADE 추가 (레시피 하드 삭제 시 채팅 세션이
--    FK로 막혀 실패하던 문제 — migrations/2026-06-19_chat_session_recipe_cascade.sql)
--  ~ refresh_token: family_id 추가 (#36 — 회전(rotation)마다 바뀌는 token_hash 대신
--    회전 전체에서 불변인 family_id로 로그아웃을 지목. 회전과 로그아웃이 같은 token_hash
--    row를 동시에 두고 경쟁하던 레이스를 근본 제거 — migrations/2026-06-23_refresh_token_family_id.sql)
--  + password_reset_token 신설 (비밀번호 재설정 — 원본은 메일 링크에만, DB엔 SHA-256
--    해시·짧은 만료·1회용 — migrations/2026-06-23_password_reset_token.sql)
--
-- v6.6 → v6.7
--  + food_embedding 신설 (음식명 임베딩 저장 — 사진 분석 결과 매칭·시맨틱 검색용).
--    MySQL 8.4는 네이티브 VECTOR 타입이 없어 벡터를 JSON 배열로 저장하고, 앱이 기동 시
--    메모리로 로드해 코사인 유사도를 계산한다. food 1:1, food 삭제 시 CASCADE.

CREATE DATABASE IF NOT EXISTS nyamnyam
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE nyamnyam;


-- 1. 유저
CREATE TABLE users (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    nickname          VARCHAR(50)   NOT NULL,
    avatar_url        VARCHAR(2000) NULL,
    height_cm         INT           NULL,
    weight_kg         FLOAT         NULL,
    target_weight_kg  FLOAT         NULL,
    target_kcal       INT           NULL,
    macro_carb_pct    INT           NULL,
    macro_protein_pct INT           NULL,
    macro_fat_pct     INT           NULL,
    is_onboarded      BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at        TIMESTAMP     NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. 인증 정보
CREATE TABLE auth_identity (
    id            BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT       NOT NULL,
    provider      VARCHAR(20)  NOT NULL,           -- kakao, email
    provider_uid  VARCHAR(255) NULL,               -- 카카오용
    email         VARCHAR(255) NULL,
    password_hash VARCHAR(255) NULL,               -- 이메일 로그인용
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_auth_user     FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uk_provider_uid  UNIQUE (provider, provider_uid),
    CONSTRAINT uk_email_login   UNIQUE (provider, email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. refresh 토큰 (유효한 토큰만 보관 — 로그아웃/재발급 시 삭제)
CREATE TABLE refresh_token (
    id         BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    token_hash CHAR(64)     NOT NULL,              -- SHA-256 hex (원본 JWT는 서버 메모리에만 존재)
    family_id  CHAR(36)     NOT NULL,              -- 로그인 1회= 신규 UUID, 이후 회전(rotation)에도 유지
    expires_at TIMESTAMP    NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rt_user    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uk_rt_token   UNIQUE (token_hash),
    INDEX idx_rt_user (user_id),
    INDEX idx_rt_family (family_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 비밀번호 재설정 토큰 — 원본은 메일 링크로만 전달, DB엔 SHA-256 해시만 저장. 1회용·짧은 만료.
CREATE TABLE password_reset_token (
    id         BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    token_hash CHAR(64)     NOT NULL,              -- SHA-256 hex (원본은 메일 링크에만 존재)
    expires_at TIMESTAMP    NOT NULL,
    used_at    TIMESTAMP    NULL,                  -- 사용 시각(1회용 — 한 번 쓰면 NOT NULL)
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_prt_user   FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uk_prt_token  UNIQUE (token_hash),
    INDEX idx_prt_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. 식사 기록
CREATE TABLE meal_entry (
    id         BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    eaten_at   TIMESTAMP    NOT NULL,
    slot       VARCHAR(20)  NOT NULL,               -- breakfast, lunch, dinner, snack, custom
    slot_label VARCHAR(50)  NULL,                   -- slot=custom일 때 유저 입력
    photo_url  VARCHAR(2000) NULL,
    status     VARCHAR(20)  NOT NULL,               -- uploaded, analyzing, done, failed
    kcal       INT          NULL,
    carb_g     FLOAT        NULL,
    protein_g  FLOAT        NULL,
    fat_g      FLOAT        NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_meal_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_meal_user_eaten (user_id, eaten_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. 음식 마스터 (식약처 식품영양성분DB 적재) — meal_food_item FK 대상이라 앞에 위치
CREATE TABLE food (
    id        BIGINT       AUTO_INCREMENT PRIMARY KEY,
    food_code VARCHAR(50)  NOT NULL,               -- 식약처 식품코드
    name      VARCHAR(255) NOT NULL,               -- 식품명
    maker     VARCHAR(255) NULL,                   -- 업체명/브랜드
    category  VARCHAR(100) NULL,                   -- 식품분류
    kcal      INT          NULL,                   -- 100g(ml)당
    carb_g    FLOAT        NULL,
    protein_g FLOAT        NULL,
    fat_g     FLOAT        NULL,
    source    VARCHAR(20)  NOT NULL DEFAULT 'normal', -- normal=음식DB, processed=가공식품DB
    updated_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_food_code UNIQUE (food_code),
    INDEX idx_food_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5-1. 음식 임베딩 (음식명 벡터 — 사진 분석 매칭·시맨틱 검색용)
-- MySQL 8.4는 VECTOR 타입이 없어 임베딩을 JSON 배열(float)로 저장한다.
-- 검색은 앱 기동 시 전체를 메모리로 로드해 코사인 유사도로 계산한다(food/embedding 모듈).
CREATE TABLE food_embedding (
    food_id    BIGINT       NOT NULL PRIMARY KEY,     -- food.id 1:1
    model      VARCHAR(50)  NOT NULL,                 -- 생성 모델 (예: text-embedding-3-small)
    dims       SMALLINT     NOT NULL,                 -- 차원 수 (예: 256)
    embedding  JSON         NOT NULL,                 -- 정규화 전 float 배열
    updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_food_embedding_food FOREIGN KEY (food_id) REFERENCES food(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. 음식 항목 (식사별 음식)
CREATE TABLE meal_food_item (
    id            BIGINT  AUTO_INCREMENT PRIMARY KEY,
    meal_entry_id BIGINT  NOT NULL,
    food_id       BIGINT  NULL,                    -- food.id 참조(검색 추가). AI 추출은 NULL
    name          VARCHAR(100) NULL,
    grams         FLOAT   NULL,                    -- 섭취량(g)
    kcal          INT     NULL,
    carb_g        FLOAT   NULL,
    protein_g     FLOAT   NULL,
    fat_g         FLOAT   NULL,
    is_ai_estimated BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_fooditem_meal FOREIGN KEY (meal_entry_id) REFERENCES meal_entry(id) ON DELETE CASCADE,
    CONSTRAINT fk_fooditem_food FOREIGN KEY (food_id)       REFERENCES food(id),
    INDEX idx_fooditem_meal (meal_entry_id),
    INDEX idx_fooditem_food (food_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. 레시피
CREATE TABLE recipe (
    id               BIGINT        AUTO_INCREMENT PRIMARY KEY,
    uploader_user_id BIGINT        NULL,            -- NULL: 탈퇴 유저 레시피 보존
    title            VARCHAR(255)  NOT NULL,
    source           VARCHAR(20)   NOT NULL,        -- youtube, instagram
    source_url       VARCHAR(2000) NOT NULL,
    duration_sec     INT           NULL,
    thumbnail_url    VARCHAR(2000) NULL,
    kcal             INT           NULL,
    carb_g           FLOAT         NULL,
    protein_g        FLOAT         NULL,
    fat_g            FLOAT         NULL,
    cook_minutes     INT           NULL,
    difficulty       VARCHAR(20)   NULL,            -- easy, medium, hard
    save_count       INT           NOT NULL DEFAULT 0,
    status           VARCHAR(20)   NOT NULL,        -- processing, review, live, failed
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_recipe_user       FOREIGN KEY (uploader_user_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT uk_recipe_source_url UNIQUE (source_url(768))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. 레시피 재료
CREATE TABLE recipe_ingredient (
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipe_id BIGINT       NOT NULL,
    name      VARCHAR(100) NULL,
    amount    FLOAT        NULL,
    unit      VARCHAR(20)  NULL,
    order_idx INT          NOT NULL,
    CONSTRAINT fk_ingredient_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id) ON DELETE CASCADE,
    INDEX idx_ingredient_recipe (recipe_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. 레시피 조리 단계
CREATE TABLE recipe_step (
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipe_id BIGINT        NOT NULL,
    order_idx INT           NOT NULL,
    text      VARCHAR(1000) NULL,
    CONSTRAINT fk_step_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id) ON DELETE CASCADE,
    INDEX idx_step_recipe (recipe_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. 레시피 챕터 (영상 타임스탬프)
CREATE TABLE recipe_chapter (
    id            BIGINT        AUTO_INCREMENT PRIMARY KEY,
    recipe_id     BIGINT        NOT NULL,
    order_idx     INT           NOT NULL,
    start_sec     INT           NOT NULL,
    end_sec       INT           NOT NULL,
    title         VARCHAR(255)  NULL,
    thumbnail_url VARCHAR(2000) NULL,
    CONSTRAINT fk_chapter_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id) ON DELETE CASCADE,
    INDEX idx_chapter_recipe (recipe_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. 태그
CREATE TABLE tag (
    id   BIGINT      AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    CONSTRAINT uk_tag_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. 레시피-태그 (M:N)
CREATE TABLE recipe_tag (
    recipe_id BIGINT NOT NULL,
    tag_id    BIGINT NOT NULL,
    PRIMARY KEY (recipe_id, tag_id),
    CONSTRAINT fk_recipetag_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id) ON DELETE CASCADE,
    CONSTRAINT fk_recipetag_tag    FOREIGN KEY (tag_id)    REFERENCES tag(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. 저장(북마크)
CREATE TABLE saved_recipe (
    user_id   BIGINT    NOT NULL,
    recipe_id BIGINT    NOT NULL,
    saved_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, recipe_id),
    CONSTRAINT fk_saved_user   FOREIGN KEY (user_id)   REFERENCES users(id)   ON DELETE CASCADE,
    CONSTRAINT fk_saved_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id)  ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. 스토리 (데이터만 저장 — 9:16 이미지 합성은 클라이언트가 담당)
CREATE TABLE story (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    kind        VARCHAR(20)  NOT NULL,            -- today, weekly
    story_date  DATE         NOT NULL,            -- 스토리가 대상으로 한 날짜
    total_kcal  INT          NOT NULL,            -- 선택 끼니 합계 스냅샷(생성 시점 고정, 불변)
    carb_g      FLOAT        NOT NULL,
    protein_g   FLOAT        NOT NULL,
    fat_g       FLOAT        NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_story_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_story_user (user_id, id)            -- 커서 페이지네이션(id DESC)에 맞춘 인덱스
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14-1. 스토리에 포함된 끼니(사진 소재)와 표시 순서
CREATE TABLE story_meal (
    story_id      BIGINT NOT NULL,
    meal_entry_id BIGINT NOT NULL,
    order_idx     INT    NOT NULL,                -- 세로 스택 표시 순서
    PRIMARY KEY (story_id, meal_entry_id),        -- 한 스토리에 같은 끼니 중복 불가
    CONSTRAINT fk_storymeal_story FOREIGN KEY (story_id)      REFERENCES story(id)      ON DELETE CASCADE,
    CONSTRAINT fk_storymeal_meal  FOREIGN KEY (meal_entry_id) REFERENCES meal_entry(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. 챗봇 세션 (user+recipe 유니크)
CREATE TABLE chat_session (
    id         BIGINT    AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT    NOT NULL,
    recipe_id  BIGINT    NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chatsession_user   FOREIGN KEY (user_id)   REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_chatsession_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id) ON DELETE CASCADE,
    CONSTRAINT uk_chatsession_user_recipe UNIQUE (user_id, recipe_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 16. 챗봇 메시지
CREATE TABLE chat_message (
    id         BIGINT    AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT    NOT NULL,
    role       VARCHAR(20) NOT NULL,               -- user, assistant
    content    TEXT        NOT NULL,
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chatmsg_session FOREIGN KEY (session_id) REFERENCES chat_session(id) ON DELETE CASCADE,
    INDEX idx_chatmsg_session (session_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 17. 일간 통계 캐시
CREATE TABLE daily_summary (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT NOT NULL,
    day           DATE   NOT NULL,
    kcal_total    INT    NOT NULL DEFAULT 0,
    carb_g        FLOAT  NOT NULL DEFAULT 0,
    protein_g     FLOAT  NOT NULL DEFAULT 0,
    fat_g         FLOAT  NOT NULL DEFAULT 0,
    balance_score INT    NULL,
    CONSTRAINT fk_daily_user    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uk_daily_user_day UNIQUE (user_id, day)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 18. AI 인사이트
CREATE TABLE insight (
    user_id    BIGINT      NOT NULL,
    scope      VARCHAR(20) NOT NULL,               -- daily, weekly, monthly
    content    TEXT        NULL,
    updated_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, scope),
    CONSTRAINT fk_insight_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
