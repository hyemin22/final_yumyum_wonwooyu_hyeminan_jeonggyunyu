-- db/schema.sql의 users, recipe, chat_session 테이블을 FK 동작 검증에 필요한 범위로 발췌했다.
-- 운영 스키마(특히 chat_session.recipe_id의 ON DELETE CASCADE) 변경 시 이 테스트 스키마도 함께 동기화한다.

DROP TABLE IF EXISTS chat_session;
DROP TABLE IF EXISTS recipe;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nickname VARCHAR(50) NOT NULL
);

CREATE TABLE recipe (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    uploader_user_id BIGINT NULL,
    title VARCHAR(255) NOT NULL,
    source VARCHAR(20) NOT NULL,
    source_url VARCHAR(2000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE chat_session (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    recipe_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chatsession_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_chatsession_recipe FOREIGN KEY (recipe_id) REFERENCES recipe(id) ON DELETE CASCADE,
    CONSTRAINT uk_chatsession_user_recipe UNIQUE (user_id, recipe_id)
);
