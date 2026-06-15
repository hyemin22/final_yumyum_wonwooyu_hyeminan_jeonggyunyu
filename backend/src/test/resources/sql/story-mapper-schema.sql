-- db/schema.sql의 meal_entry, story, story_meal을 매퍼 테스트에 필요한 범위로 발췌했다.
-- 운영 스키마 변경 시 이 테스트 스키마도 함께 동기화한다. (users FK는 테스트 범위 밖이라 생략)

DROP TABLE IF EXISTS story_meal;
DROP TABLE IF EXISTS story;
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
    fat_g      FLOAT
);

CREATE TABLE story (
    id         BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    kind       VARCHAR(20)  NOT NULL,
    story_date DATE         NOT NULL,
    total_kcal INT          NOT NULL,
    carb_g     FLOAT        NOT NULL,
    protein_g  FLOAT        NOT NULL,
    fat_g      FLOAT        NOT NULL,
    created_at TIMESTAMP    NOT NULL
);

CREATE TABLE story_meal (
    story_id      BIGINT NOT NULL,
    meal_entry_id BIGINT NOT NULL,
    order_idx     INT    NOT NULL,
    PRIMARY KEY (story_id, meal_entry_id),
    CONSTRAINT fk_storymeal_story FOREIGN KEY (story_id)      REFERENCES story(id)      ON DELETE CASCADE,
    CONSTRAINT fk_storymeal_meal  FOREIGN KEY (meal_entry_id) REFERENCES meal_entry(id) ON DELETE CASCADE
);
