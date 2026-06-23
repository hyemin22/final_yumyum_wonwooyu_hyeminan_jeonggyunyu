-- 이메일 가입 사용자 1명 + 살아있는 refresh 세션 1건.
-- password_hash는 임의의 BCrypt 문자열(재설정이 덮어쓰므로 값 자체는 무의미).
INSERT INTO users (id, nickname) VALUES (1, 'tester');

INSERT INTO auth_identity (user_id, provider, email, password_hash)
VALUES (1, 'email', 'user@nyam.com',
        '$2a$10$abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123');

INSERT INTO refresh_token (user_id, token_hash, family_id, expires_at)
VALUES (1, SHA2('live-session', 256), 'fam-1', TIMESTAMPADD(DAY, 7, NOW()));
