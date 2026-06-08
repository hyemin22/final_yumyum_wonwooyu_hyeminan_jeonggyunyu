# 회원 탈퇴 — 연관 데이터 정리 정책 (추후 결정사항)

> onboarding(`feat/ujk/onboarding`) 구현 중 논의된 내용. meal/recipe/chat/story 등
> 연관 도메인이 아직 구현 전이라 실제 스케줄러는 후속 작업으로 미루되, 아래
> 스키마·정책 결정은 **각 도메인 테이블을 만드는 시점에 반영**해야 한다.
> (운영 데이터가 쌓인 뒤 FK 옵션을 ALTER TABLE로 바꾸는 건 위험·고비용)

## 배경
- `docs/API.md`의 `DELETE /me`: "deleted_at 기록, 30일 후 연관 데이터 hard delete"
- 현재(`feat/ujk/onboarding`)는 soft delete(`users.deleted_at` 기록)까지만 구현,
  하드 삭제 배치는 없음 (`RefreshTokenCleanupScheduler`만 존재)
- `schema.sql` 기준 `users.id`를 참조하는 테이블: `auth_identity`, `meal_entry`,
  `recipe.uploader_user_id`, `saved_recipe`, `story`, `chat_session`(+`chat_message`),
  `daily/weekly/monthly_summary`, `insight`, `refresh_token`(이미 CASCADE 처리됨)

## 결정 1 — 무엇을 남기고 무엇을 지울지
- **recipe**(유튜브/인스타에서 가져온 콘텐츠)는 **보존** — 다른 유저가 저장·조회하는
  공개 콘텐츠이므로 업로더 탈퇴와 무관하게 유지. 대신 업로더 정보는 NULL 처리.
- 그 외 user 종속 테이블은 전부 개인 데이터 → **하드 삭제**

## 결정 2 — FK `ON DELETE` 정책 (각 도메인 테이블 생성 시 반영)

| 테이블 | 옵션 |
|---|---|
| `auth_identity`, `meal_entry`, `saved_recipe`, `story`, `chat_session`(+`chat_message`), `daily/weekly/monthly_summary`, `insight` | `ON DELETE CASCADE` |
| `recipe.uploader_user_id` | `NULL` 허용 + `ON DELETE SET NULL` — **적용 완료** (`schema.sql`, `ERD.dbml`) |

> `recipe.uploader_user_id`가 NULL이 되는 케이스의 화면 표시(예: "탈퇴한 사용자")는
> 프론트·백 양쪽에서 별도로 설계 필요.

## 결정 3 — 스케줄러 구현 방식 (모든 연관 도메인 구현 완료 후)
- `RefreshTokenCleanupScheduler`와 동일 패턴: `@Component` + `@Scheduled(cron=...)` + `@Transactional`
- 위치: `profile`(또는 `account`) 패키지 하위 `scheduler`
- 동작 순서 (한 트랜잭션 안에서):
  1. `deleted_at`이 30일 지난 `users` 조회
  2. **CASCADE 실행 전에** `saved_recipe`에서 해당 유저가 저장한 `recipe_id` 목록을
     조회해 `recipe.save_count`를 먼저 차감 (CASCADE는 DB가 조용히 처리하므로,
     비정규화된 카운터처럼 애플리케이션이 알아야 하는 부수효과는 미리 계산해둬야 함)
  3. `DELETE FROM users WHERE id = ?` 실행 → 나머지는 CASCADE/SET NULL이 자동 정리
- DB 트리거는 사용하지 않음 — 프로젝트 전체에 트리거가 전무하고, MyBatis로 모든 SQL을
  매퍼에 명시하는 기존 컨벤션과 어긋나기 때문

## 결정 4 — 재가입 정책 (확정: 유예기간 내 재가입 시도 = 탈퇴 취소·계정 복구)
- `auth_identity`에 `UNIQUE(provider, email)` / `UNIQUE(provider, provider_uid)` 제약이
  있어, soft delete 상태(`deleted_at` 기록됨, 아직 hard delete 전)인 계정과 같은
  이메일/카카오로 "가입"을 시도하면 단순 신규 가입으로는 충돌(409) 발생
- **정책**: 이메일 회원가입·카카오 로그인 플로우에서 `auth_identity` 조회 시 분기 추가
  - 매칭되는 identity 없음 → 정상 신규 가입
  - 있는데 연결된 `users.deleted_at IS NULL` → 기존과 동일하게 409(중복)
  - 있는데 `users.deleted_at IS NOT NULL` (= 유예기간 내) → **신규 가입이 아니라
    기존 계정 복구**(`deleted_at = NULL`)로 처리. 30일 경과로 hard delete된 뒤에는
    해당 row 자체가 없으므로 자연스럽게 정상 신규 가입 경로를 탐
- 장점: `UNIQUE` 충돌을 회피하면서, soft delete 유예기간이 본래 의도한 "탈퇴 취소"
  기능까지 자연스럽게 따라옴 (기존 (a)=재가입 차단으로 UX 저하, (b)=즉시 식별값
  정리로 유예기간 중 복구 불가 — 두 대안의 단점을 모두 피함)
- 후속 설계 필요: 복구 시 사용자에게 안내 문구(예: "탈퇴 처리된 계정을 복구했습니다")
  노출 여부, 복구 이벤트 로깅 여부는 별도 결정

## 작업 순서 제안
1. **지금 (onboarding MR)**: ~~`recipe.uploader_user_id` NULL 허용 스키마 변경~~ (적용 완료) +
   ~~`API.md` `DELETE /me` 정책 문구 구체화~~ (적용 완료) +
   ~~재가입 정책(결정 4) 확정~~ (정책 확정 — 구현은 auth 가입·로그인 플로우 작업 시 반영)
2. **각 도메인 구현 시점**: 신규 테이블 생성 시 위 FK 옵션(결정 2)을 처음부터 적용
3. **모든 연관 도메인 구현 완료 후**: 하드 삭제 스케줄러(결정 3) 구현
