-- 사용자 1 + family 'fam-reuse-1'에 살아있는 형제(회전 후 현재) refresh 토큰 1건.
-- 재사용되는 옛 토큰은 DB에 없는 상태(=이미 회전돼 소비됨)를 모사하며, 그 해시는 이 형제와 다르다.
INSERT INTO users (id, nickname) VALUES (1, 'tester');

INSERT INTO refresh_token (user_id, token_hash, family_id, expires_at)
VALUES (1, SHA2('sibling-token', 256), 'fam-reuse-1', TIMESTAMPADD(DAY, 7, NOW()));
