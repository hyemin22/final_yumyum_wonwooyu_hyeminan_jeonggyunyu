-- 마이그레이션: chat_session.recipe_id FK에 ON DELETE CASCADE 추가 (schema.sql v6.6)
--
-- 배경: docker-entrypoint-initdb.d(schema.sql)는 MySQL 볼륨을 "처음" 생성할 때만 실행된다
-- (compose.yaml 참고). 그래서 schema.sql만 고쳐서는 이미 데이터가 있는 기존 DB에
-- 이 변경이 반영되지 않는다. recipe-import 재시도(failed 레시피 재등록) 시 채팅
-- 세션이 있으면 deleteRecipe가 FK 위반(500)으로 실패하던 문제의 근본 수정.
--
-- 적용 대상: 데이터를 보존해야 하는 기존 로컬·공용·배포 DB.
-- 적용 불필요: 데이터를 초기화해도 되는 로컬 dev 환경은
--             `./dev reset` 후 `./dev up`으로 schema.sql을 새로 적용하면 충분하다.
--
-- 실행 방법 (1회):
--   mysql -u<user> -p <database> < backend/src/main/resources/db/migrations/2026-06-19_chat_session_recipe_cascade.sql

-- DROP과 ADD를 하나의 ALTER TABLE로 묶어 원자적으로 처리한다.
-- 별도 문장으로 나누면 DROP 성공 후 ADD가 권한·잠금·연결 문제로 실패할 경우
-- chat_session.recipe_id가 FK 없이 남는 위험이 있다.
ALTER TABLE chat_session
    DROP FOREIGN KEY fk_chatsession_recipe,
    ADD CONSTRAINT fk_chatsession_recipe
        FOREIGN KEY (recipe_id) REFERENCES recipe(id)
        ON DELETE CASCADE;
