-- 마이그레이션: password_reset_token 테이블 추가 (schema.sql v6.6, 비밀번호 재설정)
--
-- 배경: docker-entrypoint-initdb.d(schema.sql)는 MySQL 볼륨을 "처음" 생성할 때만 실행된다
-- (compose.yaml 참고). 그래서 schema.sql만 고쳐서는 기존 DB에 이 테이블이 생기지 않아
-- 비밀번호 재설정 INSERT가 "Table doesn't exist"로 실패한다.
--
-- 신규 테이블 추가(additive)라 데이터 손실 없음.
--
-- 적용 대상: 데이터를 보존해야 하는 기존 로컬·공용·배포 DB.
-- 적용 불필요: `./dev reset` 후 `./dev up`으로 schema.sql을 새로 적용하는 로컬 dev.
--
-- 실행 방법 (1회):
--   mysql -u<user> -p <database> < backend/src/main/resources/db/migrations/2026-06-23_password_reset_token.sql

CREATE TABLE password_reset_token (
    id         BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    token_hash CHAR(64)     NOT NULL,
    expires_at TIMESTAMP    NOT NULL,
    used_at    TIMESTAMP    NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_prt_user   FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uk_prt_token  UNIQUE (token_hash),
    INDEX idx_prt_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
