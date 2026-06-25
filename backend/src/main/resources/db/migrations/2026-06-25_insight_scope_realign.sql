-- 2026-06-25 insight scope 정합화 데이터 정리 (DDL 변경 없음)
--
-- 배경: insight 테이블은 scope ∈ {daily, weekly, monthly} 3-row 모델로 설계됐으나(schema.sql 주석),
--       런타임 코드가 한동안 scope='nutrition' 한 row에 daily+weekly+monthly를 JSON blob으로 합쳐 쓰고,
--       추천탭은 scope='daily'에 실제로는 7일 분석을 저장하는 식으로 표류했다.
--       코드를 3-row 원안으로 되돌리면서(InsightService) 더 이상 쓰지 않는 scope='nutrition' row를 정리한다.
--       scope='daily'(구 7일 분석 JSON)·'weekly'·'monthly' row는 새 코드가 다음 요청 시
--       당일 캐시 미스로 자연스럽게 덮어쓰므로 별도 정리가 필요 없다.
--
-- 이미 떠 있는 DB에 한 번 수동 적용:
--   mysql -u<user> -p nyamnyam < backend/src/main/resources/db/migrations/2026-06-25_insight_scope_realign.sql

USE nyamnyam;

DELETE FROM insight WHERE scope = 'nutrition';
