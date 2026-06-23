-- db/schema.sql의 meal_entry를 내 사진 목록·개수 매퍼 테스트 범위로 발췌했다.
-- 운영 스키마 변경 시 이 테스트 스키마도 함께 동기화한다. (users FK는 테스트 범위 밖이라 생략)

DROP TABLE IF EXISTS meal_entry;

CREATE TABLE meal_entry (
    id         BIGINT        PRIMARY KEY,
    user_id    BIGINT        NOT NULL,
    eaten_at   TIMESTAMP     NOT NULL,
    slot       VARCHAR(20)   NOT NULL,
    slot_label VARCHAR(50),
    photo_url  VARCHAR(2000),
    status     VARCHAR(20)   NOT NULL,
    kcal       INT,
    carb_g     FLOAT,
    protein_g  FLOAT,
    fat_g      FLOAT,
    created_at TIMESTAMP     NOT NULL
);
