# 회원 탈퇴 — 연관 데이터 정리 정책 (추후 결정사항)

> onboarding(`feat/ujk/onboarding`) 구현 중 논의된 내용. meal/recipe/chat/story 등
> 연관 도메인의 실제 기능(서비스·컨트롤러)은 아직 구현 전이라 하드 삭제 스케줄러는
> 후속 작업으로 미루되, **FK `ON DELETE` 옵션(결정 2)은 테이블이 이미 schema.sql에
> 만들어져 있어 운영 데이터 적재 전인 지금 일괄로 정정**(v6.4 → v6.5). 앞으로 새
> 테이블을 추가할 때도 처음부터 결정 2의 옵션을 적용해 같은 상황을 반복하지 말 것.
> (운영 데이터가 쌓인 뒤 FK 옵션을 ALTER TABLE로 바꾸는 건 위험·고비용)

## 배경
- `docs/API.md`의 `DELETE /me`: "deleted_at 기록, 30일 후 연관 데이터 hard delete"
- 현재(`feat/ujk/onboarding`)는 soft delete(`users.deleted_at` 기록)까지만 구현,
  하드 삭제 배치는 없음 (`RefreshTokenCleanupScheduler`만 존재)
- `schema.sql` 기준 `users.id`를 참조하는 테이블: `auth_identity`, `meal_entry`,
  `recipe.uploader_user_id`, `saved_recipe`, `story`, `chat_session`(+`chat_message`),
  `daily_summary`, `insight`, `refresh_token`(이미 CASCADE 처리됨)

## 결정 1 — 무엇을 남기고 무엇을 지울지
- **recipe**(유튜브/인스타에서 가져온 콘텐츠)는 **보존** — 다른 유저가 저장·조회하는
  공개 콘텐츠이므로 업로더 탈퇴와 무관하게 유지. 대신 업로더 정보는 NULL 처리.
- 그 외 user 종속 테이블은 전부 개인 데이터 → **하드 삭제**

## 결정 2 — FK `ON DELETE` 정책

| 테이블 | 옵션 |
|---|---|
| `auth_identity`, `meal_entry`, `saved_recipe`, `story`, `chat_session`(+`chat_message`), `daily_summary`, `insight` | `ON DELETE CASCADE` — **적용 완료** (`schema.sql`/`ERD.dbml` v6.5) |
| `recipe.uploader_user_id` | `NULL` 허용 + `ON DELETE SET NULL` — **적용 완료** (`schema.sql`, `ERD.dbml`) |

> 위 테이블들은 이미 `schema.sql`에 만들어져 있던 상태라 "각 도메인 구현 시점에 반영"을
> 기다리면 운영 데이터가 쌓인 뒤 `ALTER TABLE`로 옵션을 바꿔야 하는 위험·고비용 상황이
> 됨 → 데이터 적재 전인 지금 일괄로 정정(v6.4 → v6.5). 신규 도메인 테이블을 추가로
> 만들 때도 이 표의 옵션을 그대로 적용할 것.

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

## 결정 4 — 재가입/복구 정책 (확정: 로그인 흐름에서만 복구 가능, 단 자동 복구가 아니라 사용자 확인을 거침)
- `auth_identity`에 `UNIQUE(provider, email)` / `UNIQUE(provider, provider_uid)` 제약이
  있어, soft delete 상태(`deleted_at` 기록됨, 아직 hard delete 전)인 계정과 같은
  이메일/카카오로 "가입"을 시도하면 단순 신규 가입으로는 충돌(409) 발생
- **검토했다가 폐기한 안 1**: 가입(signup) 시점에 `auth_identity` 매칭 + `users.deleted_at`
  분기를 두어 "재가입 = 복구"로 처리하는 방안 — 이메일 인증·비밀번호 검증 등 신원 확인
  없이 이메일/카카오 식별값만 일치하면 복구되므로, 공격자가 **피해자 이메일만 알아도
  탈퇴 유예기간 중인 계정을 가로챌 수 있는 구멍**이 생김 → 폐기
- **검토했다가 폐기한 안 2**: 로그인(신원 검증 통과)만으로 즉시 자동 복구 — 보안 구멍은
  없지만, 사용자가 "탈퇴했는데 다시 로그인하니 계정이 조용히 살아난다"고 오인해
  탈퇴가 안 되는 버그로 오해하는 UX 문제가 발견됨 → 자동 복구 단계 폐기, 사용자 확인
  단계를 추가하는 쪽으로 변경(2026-06-25)
- **확정 정책**: 복구는 **로그인 흐름(신원 검증 통과)에서 발견되지만, 실제 복구는
  사용자가 명시적으로 동의한 뒤에만** 수행하는 2단계 흐름
  - 가입(`/auth/email/signup`) 흐름: `auth_identity` 존재 여부만 보고 그대로 409
    (`deleted_at` 상태와 무관 — "이미 가입된 이메일이니 로그인하라"로 유도)
  - 로그인(`/auth/email/login`, `/auth/kakao`) 흐름: 비밀번호 매칭(이메일) 또는
    카카오 OAuth 인증(카카오)까지 통과했는데 연결된 `users.deleted_at IS NOT NULL`이면,
    **복구하지 않고** 409(`ACCOUNT_PENDING_RESTORE`) + 단기(10분) 복구 ticket(`restore_token`,
    JWT `type=restore`)을 응답에 실어 보냄
  - 사용자가 복구에 동의하면 `POST /auth/restore`로 그 ticket을 보내야 그제서야
    `deleted_at = NULL`로 복구되고 정상 토큰이 발급됨. 30일 경과로 hard delete된 뒤에는
    해당 row 자체가 없으므로 자연스럽게 `USER_NOT_FOUND`로 막힘(로그인·restore 양쪽 동일)
  - 구현: `feat/ujk/account-recovery`(최초 자동 복구) →
    `feat/jeonggyun/account-restore-confirm`(사용자 확인 2단계로 분리, 현재 버전) —
    `AuthService.resolveLoginUser`(로그인 시 ticket 발급) +
    `AuthService.confirmRestore`(ticket 확정 시 실제 복구), `JwtProvider.createRestoreToken`,
    `AccountPendingRestoreException`
- 장점: 신원 검증 없이는 복구 절차 자체가 시작되지 않아 계정 탈취 경로를 차단하면서도,
  실제 `deleted_at` 변경은 사용자 확인 후로 미뤄 "탈퇴가 조용히 풀린다"는 오해를 없앰
- 프론트 연동은 별도 작업(이 결정 시점엔 백엔드 API만 구현) — 카카오 콜백/이메일 로그인
  페이지에서 409 + `restore_token`을 받으면 확인 다이얼로그를 띄우고 동의 시
  `POST /auth/restore`를 호출해야 함
- 후속 설계 필요: 복구 확정 시 사용자에게 안내 문구(예: "탈퇴 처리된 계정을 복구했습니다")
  노출 여부, 복구 이벤트 로깅 여부는 별도 결정

## 알려진 한계 — soft delete 직후에도 기존 access token은 최대 1시간 유효
- `deleteAccount`는 `refresh_token`만 즉시 삭제함. access token(JWT)은 stateless라
  서버가 즉시 무효화할 수 없고, 서명·만료가 유효한 한 `jwt.access-expiry-ms`
  (현재 1시간) 동안 계속 인증을 통과함
- `JwtAuthFilter`는 서명·만료·타입만 검증하고 DB의 `deleted_at` 상태는 보지 않음
- 현재(`profile`)는 모든 서비스 메서드가 `findActiveUser`(`deleted_at IS NULL` 체크)를
  거쳐서 탈퇴 직후 바로 404(`USER_NOT_FOUND`)로 막히지만, 앞으로 추가될
  `meal`/`recipe`/`chat`/`story` 등 도메인 서비스가 동일한 활성 체크를 빠뜨리면
  탈퇴 후에도 최대 1시간 동안 기존 access token으로 요청이 통과하는 구멍이 생길 수 있음
- 후속 검토: 매 도메인이 개별적으로 활성 체크를 기억해야 하는 구조는 누락 위험이 있으므로,
  필터/인터셉터 레벨에서 `deleted_at`을 공통으로 체크하는 장치 도입을 검토할 것

## 작업 순서 제안
1. **지금 (onboarding MR)**: ~~`recipe.uploader_user_id` NULL 허용 스키마 변경~~ (적용 완료) +
   ~~`API.md` `DELETE /me` 정책 문구 구체화~~ (적용 완료) +
   ~~재가입/복구 정책(결정 4) 확정 및 구현~~ (`feat/ujk/account-recovery`에서 로그인 흐름 복구로 구현 완료) +
   ~~기존 테이블 FK `ON DELETE CASCADE` 일괄 정정(결정 2)~~ (적용 완료, schema.sql/ERD.dbml v6.5)
2. **신규 도메인 테이블 추가 시**: 결정 2의 FK 옵션 표를 그대로 적용해 처음부터 일치시킬 것
3. **모든 연관 도메인 구현 완료 후**: 하드 삭제 스케줄러(결정 3) 구현
