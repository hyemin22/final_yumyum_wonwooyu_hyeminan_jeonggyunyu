-- 2026-06-24 food_embedding 신설 (ERD v6.6 → v6.7)
--
-- 목적: 음식명 임베딩을 저장해 (1) 사진 분석 결과의 음식명을 food 마스터에 매칭하고
--       (2) 유저 음식 검색을 시맨틱(유사도) 검색으로 확장한다.
--
-- MySQL 8.4에는 네이티브 VECTOR 타입/인덱스가 없으므로 임베딩을 JSON 배열(float)로 저장하고,
-- 검색은 애플리케이션이 기동 시 전체를 메모리로 로드해 코사인 유사도로 계산한다.
--
-- docker-entrypoint-initdb.d는 최초 볼륨 생성 시에만 실행되므로, 이미 떠 있는 DB에는
-- 이 파일을 한 번 수동 적용해야 한다:
--   mysql -u<user> -p nyamnyam < backend/src/main/resources/db/migrations/2026-06-24_food_embedding.sql
--
-- 적용 후, 임베딩 값은 백필로 채운다(앱: FOOD_EMBEDDING_BACKFILL_ON_STARTUP=true 로 1회 기동).

USE nyamnyam;

CREATE TABLE IF NOT EXISTS food_embedding (
    food_id    BIGINT       NOT NULL PRIMARY KEY,
    model      VARCHAR(50)  NOT NULL,
    dims       SMALLINT     NOT NULL,
    embedding  JSON         NOT NULL,
    updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_food_embedding_food FOREIGN KEY (food_id) REFERENCES food(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
