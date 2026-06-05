# 냠냠 (nyamnyam)

식단 기록 + 레시피 앱. 사진으로 식사 등록 → AI 영양 분석, 유튜브/인스타 레시피 가져오기, 통계·스토리 제공. **모노레포**.

## 구조
- `backend/` : Spring Boot 3.5 + MyBatis + MySQL
- `frontend/` : 프론트엔드
- `docs/` : 공용 문서 (백·프론트 양쪽 참조)

## 핵심 참고 파일 (먼저 읽기)
- API 명세: `docs/API.md`
- ERD: `docs/ERD.dbml`
- DDL(스키마): `backend/src/main/resources/db/schema.sql`

코드 작업 전, 관련 도메인의 API.md·schema.sql을 먼저 확인할 것. 둘은 코드와 같은 PR에서 함께 갱신한다(특히 API.md는 자주 바뀜).

---

## 설계 규칙

- **PK**: 모든 테이블 `BIGINT AUTO_INCREMENT`. (ERD.dbml엔 `ulid`로 표기돼 있으나 실제 구현은 BIGINT — 표기와 구현이 다름에 주의)
- **문자셋**: `utf8mb4` / `utf8mb4_unicode_ci`
- **AI 분석 원본**(추정치·raw 응답)은 **S3 보관**. DB에는 유저에게 보이는 최종/수정 가능 상태만 저장.
- **음식 DB**: `food` 테이블은 식약처 식품영양성분DB를 적재한 것. `/foods/search`는 이 테이블 조회(외부 API 실시간 호출 아님). 영양 재계산은 `food.base_amount_g`(기준량) 기준 × (grams ÷ base_amount_g).
- **인증**: USER 1:N AUTH_IDENTITY. 카카오·이메일 동등. 이메일 가입 중복은 `UNIQUE(provider, email)`로 차단(중복 시 409).

## 문서화 규칙

- **API 명세 소스 오브 트루스는 `docs/API.md`** — Swagger UI는 개발 중 테스트 도구로만 사용.
- Controller에 `@Operation`·`@ApiResponse` 어노테이션은 필수 아님. 단, 인증이 필요한 엔드포인트에는 `@SecurityRequirement(name = "bearerAuth")` 추가.
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`

## API 규약

- **페이지네이션**: 목록/피드는 **cursor 방식**(`?cursor=&limit=`), 응답에 `next_cursor`. 오프셋(`page`) 사용 금지.
- **ASYNC 패턴**: `POST`가 `{ id, status }` 즉시 반환 → 클라가 `.../status` 폴링(1.5~2초). status는 영속 상태(DB 저장). 세부 진행단계(import의 download/transcript/… 등)는 **DB 미저장 휘발성 진행률**, 캐시에서 읽어 표시만.
- 분류는 **TAG로만** 처리(별도 category 없음).

---

## 커밋 규칙

형식: `[type]: [설명]`
- 설명은 **한글**, 마침표 생략, 과거시제 금지 (수정했음 ❌ → 수정 ✅)
- type: `feat`(기능) / `fix`(버그) / `docs`(문서) / `refactor`(구조개선) / `chore`(빌드·패키지)
- 커밋은 잘게, 기능 흐름 따라 분리. `wip`·`ㅇㅇ`·`fix2` 같은 의미 없는 메시지 금지.

예시:
```
feat: 로그인 폼 유효성 검사 추가
fix: 결제 페이지 레이아웃 깨짐 수정
refactor: DB 연결 로직 클래스화
```

## 브랜치 규칙

- 구조: `main`(배포·직접 push 금지) ← `develop`(통합) ← `feat/...`·`fix/...`
- 명명: `[type]/[이니셜]/[작업내용]` (예: `feat/kcs/login`)
- **브랜치 하나 = MR 하나 = 기능 하나.** MR 대상은 항상 `develop`, 1명 이상 Approve 후 머지.
- **rebase 금지** — 충돌은 merge로 해결, 상대 코드 임의 수정 금지.

## 표준 우선 원칙

규모가 작다는 이유로 표준을 벗어난 구현을 택하지 않는다. 아래는 과거에 실제로 어긋난 사례 — 같은 실수 반복 금지.

- **에러 응답**: 커스텀 `ErrorResponse` 클래스 금지. RFC 7807 **ProblemDetail** 사용 (`ResponseEntityExceptionHandler` 상속).
- **카카오 OAuth**: 프론트가 받은 액세스 토큰을 백엔드에 그대로 전달하는 토큰 릴레이 방식 금지. **Authorization Code Flow** 사용 — 프론트는 code만 받아 백엔드에 전달, 백엔드가 code → 액세스 토큰 교환.
- 표준·스펙이 존재하는 영역(인증, HTTP 에러, 페이지네이션 등)에서 새 구현을 시작하기 전에 해당 표준을 먼저 확인할 것.

## 절대 금지

- 비밀값(DB 비번·API 키 등) 커밋 금지. `application-local.properties`로 분리하고 gitignore. 명세·코드에 하드코딩 금지.
- `main` 직접 push, rebase 금지.
- **빌드 도구는 Maven** — `./gradlew` 사용 금지. 테스트는 `mvn test`.

---

## 작업 시 행동

- 위치를 모를 땐 추측하지 말고 위 "핵심 참고 파일"을 먼저 읽는다.
- 스키마/API를 바꾸면 `docs/`와 `schema.sql`을 같은 변경에서 함께 업데이트한다.
- 새 컨벤션이 정해지거나 구조가 바뀌면 이 파일(CLAUDE.md)도 갱신한다.
