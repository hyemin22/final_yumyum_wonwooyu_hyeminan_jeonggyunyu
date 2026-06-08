-- 냠냠 DDL (ERD v6.2 기반)
-- PK: BIGINT AUTO_INCREMENT, 문자셋 utf8mb4
-- 실행 전 USE nyamnyam; 확인
--
-- v6 → v6.1 변경점
--  + food 신설 (식약처 식품영양성분DB 적재 — meal_food_item FK 대상이라 앞에 위치)
--  ~ meal_food_item: food_id(FK→food), grams 추가 (그램 수정 시 자동 재계산용)
--  ~ story: status 추가 (렌더 비동기 폴링)
--  ~ auth_identity: UNIQUE(provider, email) 추가 (이메일 가입 중복 방지)
--
-- v6.1 → v6.2 변경점
--  ~ URL 컬럼 전체: VARCHAR(500) → VARCHAR(2000)
--  ~ recipe.source_url UNIQUE: prefix 768자 적용 (utf8mb4 인덱스 한도 대응)
--  ~ auth_identity.uk_provider_uid: UNIQUE(provider_uid) → UNIQUE(provider, provider_uid)
--  ~ meal_food_item: is_ai_estimated 추가 (식약처DB vs AI 추정치 구분 플래그)
--
-- v6.2 → v6.3 변경점
--  ~ food: serving_g 삭제 (1인분 그램 입력 제거)
--  ~ food: source 추가 VARCHAR(20) NOT NULL DEFAULT 'normal' (normal=음식DB, processed=가공식품DB)

USE nyamnyam;


-- 1. 유저
CREATE TABLE users (
                       id                BIGINT AUTO_INCREMENT PRIMARY KEY,
                       nickname          VARCHAR(50) NOT NULL,
                       avatar_url        VARCHAR(2000) NULL,
                       height_cm         INT NULL,
                       weight_kg         FLOAT NULL,
                       target_weight_kg  FLOAT NULL,
                       target_kcal       INT NULL,
                       macro_carb_pct    INT NULL,
                       macro_protein_pct INT NULL,
                       macro_fat_pct     INT NULL,
                       is_onboarded      BOOLEAN NOT NULL DEFAULT FALSE,
                       created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       updated_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                       deleted_at        TIMESTAMP NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. 인증 정보
CREATE TABLE auth_identity (
                               id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                               user_id       BIGINT NOT NULL,
                               provider      VARCHAR(20) NOT NULL,            -- kakao, email
                               provider_uid  VARCHAR(255) NULL,               -- 카카오용
                               email         VARCHAR(255) NULL,
                               password_hash VARCHAR(255) NULL,               -- 이메일 로그인용
                               updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                               CONSTRAINT fk_auth_user FOREIGN KEY (user_id) REFERENCES users(id),
                               CONSTRAINT uk_provider_uid UNIQUE (provider, provider_uid), -- 카카오 계정 중복 방지
                               CONSTRAINT uk_email_login UNIQUE (provider, email)      -- 이메일 가입 중복 방지(provider별 스코프)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. 식사 기록
CREATE TABLE meal_entry (
                            id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                            user_id    BIGINT NOT NULL,
                            eaten_at   TIMESTAMP NOT NULL,
                            slot       VARCHAR(20) NOT NULL,               -- breakfast, lunch, dinner, snack, custom
                            slot_label VARCHAR(50) NULL,                   -- slot=custom일 때 유저 입력
                            photo_url  VARCHAR(2000) NULL,
                            status     VARCHAR(20) NOT NULL,               -- uploaded, analyzing, done, failed
                            kcal       INT NULL,
                            carb_g     FLOAT NULL,
                            protein_g  FLOAT NULL,
                            fat_g      FLOAT NULL,
                            created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            CONSTRAINT fk_meal_user FOREIGN KEY (user_id) REFERENCES users(id),
                            INDEX idx_meal_user_eaten (user_id, eaten_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. 음식 마스터 (식약처 식품영양성분DB 적재) — meal_food_item FK 대상이라 먼저 생성
CREATE TABLE food (
                      id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                      food_code     VARCHAR(50)  NOT NULL,           -- 식약처 식품코드
                      name          VARCHAR(255) NOT NULL,           -- 식품명
                      maker         VARCHAR(255) NULL,               -- 업체명/브랜드
                      category      VARCHAR(100) NULL,               -- 식품분류
                      base_amount_g FLOAT NOT NULL DEFAULT 100,      -- 영양성분 기준량(g)
                      kcal          INT   NULL,                      -- 기준량당
                      carb_g        FLOAT NULL,
                      protein_g     FLOAT NULL,
                      fat_g         FLOAT NULL,
                      source        VARCHAR(20) NOT NULL DEFAULT 'normal', -- normal=음식DB, processed=가공식품DB
                      updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                      CONSTRAINT uk_food_code UNIQUE (food_code),
                      INDEX idx_food_name (name)                     -- 검색용(접두 매칭). 부분일치·초성은 추후 FULLTEXT/검색엔진 검토
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. 음식 항목 (식사별 음식)
CREATE TABLE meal_food_item (
                                id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                                meal_entry_id BIGINT NOT NULL,
                                food_id         BIGINT NULL,                   -- food.id 참조(검색 추가 음식). AI 추출은 NULL
                                name            VARCHAR(100) NULL,
                                grams           FLOAT NULL,                    -- 섭취량(g), 재계산 기준
                                kcal            INT NULL,
                                carb_g          FLOAT NULL,
                                protein_g       FLOAT NULL,
                                fat_g           FLOAT NULL,
                                is_ai_estimated BOOLEAN NOT NULL DEFAULT FALSE, -- TRUE: AI 추정치, FALSE: 식약처DB 기반
                                CONSTRAINT fk_fooditem_meal FOREIGN KEY (meal_entry_id) REFERENCES meal_entry(id),
                                CONSTRAINT fk_fooditem_food FOREIGN KEY (food_id) REFERENCES food(id),
                                INDEX idx_fooditem_meal (meal_entry_id),
                                INDEX idx_fooditem_food (food_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. 레시피
CREATE TABLE recipe (
                        id               BIGINT AUTO_INCREMENT PRIMARY KEY,
                        uploader_user_id BIGINT NULL,
                        title            VARCHAR(255) NOT NULL,
                        source           VARCHAR(20) NOT NULL,         -- youtube, instagram
                        source_url       VARCHAR(2000) NOT NULL,
                        duration_sec     INT NULL,
                        thumbnail_url    VARCHAR(2000) NULL,
                        kcal             INT NULL,
                        carb_g           FLOAT NULL,
                        protein_g        FLOAT NULL,
                        fat_g            FLOAT NULL,
                        cook_minutes     INT NULL,
                        difficulty       VARCHAR(20) NULL,             -- easy, medium, hard
                        save_count       INT NOT NULL DEFAULT 0,
                        status           VARCHAR(20) NOT NULL,         -- processing, live, failed
                        created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        CONSTRAINT fk_recipe_user FOREIGN KEY (uploader_user_id) REFERENCES users(id) ON DELETE SET NULL,
                        CONSTRAINT uk_recipe_source_url UNIQUE (source_url(768))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. 레시피 재료
CREATE TABLE recipe_ingredient (
                                   id        BIGINT AUTO_INCREMENT PRIMARY KEY,
                                   recipe_id BIGINT NOT NULL,
                                   name      VARCHAR(100) NULL,
                                   amount    FLOAT NULL,
                                   unit      VARCHAR(20) NULL,
                                   order_idx INT NOT NULL,
                                   CONSTRAINT fk_ingredient_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id),
                                   INDEX idx_ingredient_recipe (recipe_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. 레시피 조리 단계
CREATE TABLE recipe_step (
                             id        BIGINT AUTO_INCREMENT PRIMARY KEY,
                             recipe_id BIGINT NOT NULL,
                             order_idx INT NOT NULL,
                             text      VARCHAR(1000) NULL,
                             CONSTRAINT fk_step_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id),
                             INDEX idx_step_recipe (recipe_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. 레시피 챕터 (영상 타임스탬프)
CREATE TABLE recipe_chapter (
                                id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                                recipe_id     BIGINT NOT NULL,
                                order_idx     INT NOT NULL,
                                start_sec     INT NOT NULL,
                                end_sec       INT NOT NULL,
                                title         VARCHAR(255) NULL,
                                thumbnail_url VARCHAR(2000) NULL,
                                CONSTRAINT fk_chapter_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id),
                                INDEX idx_chapter_recipe (recipe_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. 태그
CREATE TABLE tag (
                     id   BIGINT AUTO_INCREMENT PRIMARY KEY,
                     name VARCHAR(50) NOT NULL,
                     CONSTRAINT uk_tag_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. 레시피-태그 (M:N, 복합 PK)
CREATE TABLE recipe_tag (
                            recipe_id BIGINT NOT NULL,
                            tag_id    BIGINT NOT NULL,
                            PRIMARY KEY (recipe_id, tag_id),
                            CONSTRAINT fk_recipetag_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id),
                            CONSTRAINT fk_recipetag_tag FOREIGN KEY (tag_id) REFERENCES tag(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. 저장(북마크) (복합 PK)
CREATE TABLE saved_recipe (
                              user_id   BIGINT NOT NULL,
                              recipe_id BIGINT NOT NULL,
                              saved_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              PRIMARY KEY (user_id, recipe_id),
                              CONSTRAINT fk_saved_user FOREIGN KEY (user_id) REFERENCES users(id),
                              CONSTRAINT fk_saved_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. 스토리
CREATE TABLE story (
                       id           BIGINT AUTO_INCREMENT PRIMARY KEY,
                       user_id      BIGINT NOT NULL,
                       kind         VARCHAR(20) NOT NULL,             -- today, weekly
                       status       VARCHAR(20) NOT NULL DEFAULT 'rendering',  -- rendering, done, failed
                       rendered_url VARCHAR(2000) NULL,               -- 완료 시 최종 PNG (그전엔 NULL)
                       created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       CONSTRAINT fk_story_user FOREIGN KEY (user_id) REFERENCES users(id),
                       INDEX idx_story_user (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. 챗봇 세션 (user+recipe 유니크)
CREATE TABLE chat_session (
                              id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                              user_id    BIGINT NOT NULL,
                              recipe_id  BIGINT NOT NULL,
                              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              CONSTRAINT fk_chatsession_user FOREIGN KEY (user_id) REFERENCES users(id),
                              CONSTRAINT fk_chatsession_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id),
                              CONSTRAINT uk_chatsession_user_recipe UNIQUE (user_id, recipe_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. 챗봇 메시지
CREATE TABLE chat_message (
                              id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                              session_id BIGINT NOT NULL,
                              role       VARCHAR(20) NOT NULL,               -- user, assistant
                              content    TEXT NOT NULL,
                              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              CONSTRAINT fk_chatmsg_session FOREIGN KEY (session_id) REFERENCES chat_session(id),
                              INDEX idx_chatmsg_session (session_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 16. 일간 통계 캐시 (user+day 유니크)
CREATE TABLE daily_summary (
                               id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                               user_id       BIGINT NOT NULL,
                               day           DATE NOT NULL,
                               kcal_total    INT NOT NULL DEFAULT 0,
                               carb_g        FLOAT NOT NULL DEFAULT 0,
                               protein_g     FLOAT NOT NULL DEFAULT 0,
                               fat_g         FLOAT NOT NULL DEFAULT 0,
                               balance_score INT NULL,                        -- 0..100, 산정방식 TBD
                               CONSTRAINT fk_daily_user FOREIGN KEY (user_id) REFERENCES users(id),
                               CONSTRAINT uk_daily_user_day UNIQUE (user_id, day)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 17. 주간 통계 캐시 (user+week_start 유니크)
CREATE TABLE weekly_summary (
                                id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                                user_id       BIGINT NOT NULL,
                                week_start    DATE NOT NULL,                   -- 주 시작일(월요일)
                                kcal_total    INT NOT NULL DEFAULT 0,
                                carb_g        FLOAT NOT NULL DEFAULT 0,
                                protein_g     FLOAT NOT NULL DEFAULT 0,
                                fat_g         FLOAT NOT NULL DEFAULT 0,
                                balance_score INT NULL,
                                CONSTRAINT fk_weekly_user FOREIGN KEY (user_id) REFERENCES users(id),
                                CONSTRAINT uk_weekly_user_week UNIQUE (user_id, week_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 18. 월간 통계 캐시 (user+year+month 유니크)
CREATE TABLE monthly_summary (
                                 id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                                 user_id       BIGINT NOT NULL,
                                 year          INT NOT NULL,
                                 month         INT NOT NULL,
                                 kcal_total    INT NOT NULL DEFAULT 0,
                                 carb_g        FLOAT NOT NULL DEFAULT 0,
                                 protein_g     FLOAT NOT NULL DEFAULT 0,
                                 fat_g         FLOAT NOT NULL DEFAULT 0,
                                 balance_score INT NULL,
                                 CONSTRAINT fk_monthly_user FOREIGN KEY (user_id) REFERENCES users(id),
                                 CONSTRAINT uk_monthly_user_ym UNIQUE (user_id, year, month)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 19. AI 인사이트 (user+scope 복합 PK)
CREATE TABLE insight (
                         user_id    BIGINT NOT NULL,
                         scope      VARCHAR(20) NOT NULL,               -- daily, weekly, monthly
                         content    TEXT NULL,
                         updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                         PRIMARY KEY (user_id, scope),
                         CONSTRAINT fk_insight_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 20. refresh 토큰 (유효한 토큰만 보관 — 로그아웃/재발급 시 삭제)
CREATE TABLE refresh_token (
                               id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                               user_id    BIGINT NOT NULL,
                               token      VARCHAR(500) NOT NULL,
                               expires_at TIMESTAMP NOT NULL,
                               created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               CONSTRAINT fk_rt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                               CONSTRAINT uk_rt_token UNIQUE (token),
                               INDEX idx_rt_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
