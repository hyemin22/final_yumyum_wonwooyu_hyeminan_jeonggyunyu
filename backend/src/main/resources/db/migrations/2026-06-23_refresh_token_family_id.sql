-- 마이그레이션: refresh_token.family_id 컬럼 + idx_rt_family 인덱스 추가 (schema.sql v6.6, #36)
--
-- 배경: docker-entrypoint-initdb.d(schema.sql)는 MySQL 볼륨을 "처음" 생성할 때만 실행된다
-- (compose.yaml 참고). 그래서 schema.sql만 고쳐서는 이미 데이터가 있는 기존 DB에 family_id가
-- 추가되지 않는다. family_id CHAR(36) NOT NULL을 참조하는 신규 로그인·회전(rotation) INSERT가
-- "Unknown column 'family_id'"로 전부 실패해 인증이 깨진다. 그 근본 수정.
--
-- 백필 정책: family_id는 "로그인 1회"를 식별하는 회전 추적 값이라, 기존 토큰에 소급해 의미 있는
-- 값을 부여할 수 없다. 가장 단순·안전하게 기존 refresh_token을 전부 비워 재로그인을 강제한다.
-- (access는 단기 만료라 영향이 작고, refresh만 무효화 → 다음 회전 시 자연스럽게 재로그인된다.)
-- 부수효과로 #36이 지적한 "배포 이전 발급 refresh(family_id claim 없음)의 로그아웃 무음 no-op"
-- 구간도 함께 사라진다(legacy 토큰이 DB에 남지 않으므로).
--
-- 적용 대상: 데이터를 보존해야 하는 기존 로컬·공용·배포 DB.
-- 적용 불필요: 데이터를 초기화해도 되는 로컬 dev 환경은
--             `./dev reset` 후 `./dev up`으로 schema.sql을 새로 적용하면 충분하다.
--
-- 실행 방법 (1회):
--   mysql -u<user> -p <database> < backend/src/main/resources/db/migrations/2026-06-23_refresh_token_family_id.sql

-- 1) 기존 토큰 제거 — NOT NULL 컬럼을 기본값 없이 추가하려면 먼저 테이블을 비워야 한다(재로그인 강제).
--    TRUNCATE를 쓰면 WHERE 없는 DELETE를 막는 MySQL safe-update mode(Workbench 기본값,
--    Error 1175)에 걸리지 않는다. refresh_token을 참조하는 FK가 없어 TRUNCATE가 허용된다.
TRUNCATE TABLE refresh_token;

-- 2) family_id 컬럼 + 복합 인덱스 추가 (schema.sql의 refresh_token 정의와 동일).
--    컬럼과 인덱스를 하나의 ALTER TABLE로 묶어 원자적으로 처리한다.
ALTER TABLE refresh_token
    ADD COLUMN family_id CHAR(36) NOT NULL AFTER token_hash,
    ADD INDEX idx_rt_family (family_id, user_id);
