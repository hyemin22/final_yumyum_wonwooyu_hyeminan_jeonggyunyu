DROP TABLE IF EXISTS monthly_summary;
DROP TABLE IF EXISTS weekly_summary;
DROP TABLE IF EXISTS daily_summary;
DROP TABLE IF EXISTS meal_food_item;
DROP TABLE IF EXISTS meal_entry;
DROP TABLE IF EXISTS food;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    id BIGINT PRIMARY KEY,
    nickname VARCHAR(50) NOT NULL,
    avatar_url VARCHAR(2000) NULL,
    height_cm INT NULL,
    weight_kg FLOAT NULL,
    target_weight_kg FLOAT NULL,
    target_kcal INT NULL,
    macro_carb_pct INT NULL,
    macro_protein_pct INT NULL,
    macro_fat_pct INT NULL,
    is_onboarded BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP NULL
);

CREATE TABLE meal_entry (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    eaten_at TIMESTAMP NOT NULL,
    slot VARCHAR(20) NOT NULL,
    slot_label VARCHAR(50) NULL,
    photo_url VARCHAR(2000) NULL,
    status VARCHAR(20) NOT NULL,
    kcal INT NULL,
    carb_g FLOAT NULL,
    protein_g FLOAT NULL,
    fat_g FLOAT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_test_meal_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE food (
    id BIGINT PRIMARY KEY,
    food_code VARCHAR(50) NOT NULL,
    name VARCHAR(255) NOT NULL,
    maker VARCHAR(255) NULL,
    category VARCHAR(100) NULL,
    kcal INT NULL,
    carb_g FLOAT NULL,
    protein_g FLOAT NULL,
    fat_g FLOAT NULL,
    source VARCHAR(20) NOT NULL DEFAULT 'normal',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE meal_food_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    meal_entry_id BIGINT NOT NULL,
    food_id BIGINT NULL,
    name VARCHAR(100) NULL,
    grams FLOAT NULL,
    kcal INT NULL,
    carb_g FLOAT NULL,
    protein_g FLOAT NULL,
    fat_g FLOAT NULL,
    is_ai_estimated BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_test_item_meal
        FOREIGN KEY (meal_entry_id)
        REFERENCES meal_entry(id) ON DELETE CASCADE,
    CONSTRAINT fk_test_item_food
        FOREIGN KEY (food_id) REFERENCES food(id)
);

CREATE TABLE daily_summary (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    day DATE NOT NULL,
    kcal_total INT NOT NULL DEFAULT 0,
    carb_g FLOAT NOT NULL DEFAULT 0,
    protein_g FLOAT NOT NULL DEFAULT 0,
    fat_g FLOAT NOT NULL DEFAULT 0,
    balance_score INT NULL,
    CONSTRAINT uk_test_daily_user_day UNIQUE (user_id, day),
    CONSTRAINT fk_test_daily_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE weekly_summary (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    week_start DATE NOT NULL,
    kcal_total INT NOT NULL DEFAULT 0,
    carb_g FLOAT NOT NULL DEFAULT 0,
    protein_g FLOAT NOT NULL DEFAULT 0,
    fat_g FLOAT NOT NULL DEFAULT 0,
    balance_score INT NULL,
    CONSTRAINT uk_test_weekly_user_week UNIQUE (user_id, week_start),
    CONSTRAINT fk_test_weekly_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE monthly_summary (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    year INT NOT NULL,
    month INT NOT NULL,
    kcal_total INT NOT NULL DEFAULT 0,
    carb_g FLOAT NOT NULL DEFAULT 0,
    protein_g FLOAT NOT NULL DEFAULT 0,
    fat_g FLOAT NOT NULL DEFAULT 0,
    balance_score INT NULL,
    CONSTRAINT uk_test_monthly_user_ym UNIQUE (user_id, year, month),
    CONSTRAINT fk_test_monthly_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
