-- db/schema.sql의 recipe, tag, recipe_tag, insight 테이블을 테스트에 필요한 범위로 발췌했다.
-- 운영 스키마 변경 시 이 테스트 스키마도 함께 동기화한다.

DROP TABLE IF EXISTS recipe_tag;
DROP TABLE IF EXISTS tag;
DROP TABLE IF EXISTS recipe;
DROP TABLE IF EXISTS insight;

CREATE TABLE recipe (
    id BIGINT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    source VARCHAR(20) NOT NULL,
    source_url VARCHAR(2000) NOT NULL,
    duration_sec INT,
    thumbnail_url VARCHAR(2000),
    kcal INT,
    carb_g FLOAT,
    protein_g FLOAT,
    fat_g FLOAT,
    cook_minutes INT,
    difficulty VARCHAR(20),
    save_count INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE tag (
    id BIGINT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE recipe_tag (
    recipe_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    PRIMARY KEY (recipe_id, tag_id)
);

CREATE TABLE insight (
    user_id BIGINT NOT NULL,
    scope VARCHAR(20) NOT NULL,
    content TEXT,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, scope)
);
