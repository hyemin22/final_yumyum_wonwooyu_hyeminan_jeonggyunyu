-- db/schema.sql의 recipe, saved_recipe를 내 영상 목록·개수 매퍼 테스트 범위로 발췌했다.
-- 운영 스키마 변경 시 이 테스트 스키마도 함께 동기화한다. (users FK는 테스트 범위 밖이라 생략)

DROP TABLE IF EXISTS saved_recipe;
DROP TABLE IF EXISTS recipe;

CREATE TABLE recipe (
    id               BIGINT        PRIMARY KEY,
    uploader_user_id BIGINT,
    title            VARCHAR(255)  NOT NULL,
    source           VARCHAR(20)   NOT NULL,
    source_url       VARCHAR(2000) NOT NULL,
    duration_sec     INT,
    thumbnail_url    VARCHAR(2000),
    kcal             INT,
    cook_minutes     INT,
    difficulty       VARCHAR(20),
    save_count       INT           NOT NULL DEFAULT 0,
    status           VARCHAR(20)   NOT NULL,
    created_at       TIMESTAMP     NOT NULL
);

CREATE TABLE saved_recipe (
    user_id   BIGINT    NOT NULL,
    recipe_id BIGINT    NOT NULL,
    saved_at  TIMESTAMP NOT NULL,
    PRIMARY KEY (user_id, recipe_id)
);
