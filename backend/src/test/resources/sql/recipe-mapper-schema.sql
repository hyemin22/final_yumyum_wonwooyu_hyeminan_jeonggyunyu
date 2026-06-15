DROP TABLE IF EXISTS recipe_tag;
DROP TABLE IF EXISTS tag;
DROP TABLE IF EXISTS recipe;

CREATE TABLE recipe (
    id BIGINT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    source VARCHAR(20) NOT NULL,
    source_url VARCHAR(2000) NOT NULL,
    duration_sec INT,
    thumbnail_url VARCHAR(2000),
    kcal INT,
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
