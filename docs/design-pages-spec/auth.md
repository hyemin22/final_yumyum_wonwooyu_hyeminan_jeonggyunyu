# 페이지 명세 — AUTH · 진입

기반 프로토타입: `docs/prototype/f5-standalone.html` (런타임 SPA)

> **작성 상태(수직 슬라이스).** 이 파일은 F5 재정립의 첫 수직 슬라이스로 **`authLogin` 블록만** 작성됐다. 나머지 Auth 화면(`auth` · `authForgot1` · `authForgot2` · `authSignup` · `onboard` · `onboard2` · `onboard3`)은 Step 4(그룹 루프)에서 동일 스키마로 포팅·보강한다. 진행 추적은 `_structure-rebuild-plan.md` §6.2.

## 프로토타입 진입 방법

1. `docs/prototype/f5-standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).
4. 기계 추출 근거 — 구조: `node docs/prototype/extract-structure.mjs <id>` → `docs/prototype/structure/<id>.json`(아웃라인·인터랙티브·a11y) · 캡처: `node docs/prototype/capture-screens.mjs <id>` → `docs/design-pages-spec/captures/<id>-{app,web}.png`. 레지스트리 권위는 `structure/_routes.json`(`{ id, group, label, app, web, to }`).

## 카테고리 공통 규약

- 이메일 가입 중복 차단: `UNIQUE(provider, email)` — 중복 시 409 응답.
- USER 1:N AUTH_IDENTITY 구조. 카카오·이메일 계정 동등.
- 인증 토큰 보유 시 `/home` 으로 리다이렉트 (진입 화면에서 확인).

---

### authLogin — 이메일 로그인

- **prototype.id**: `authLogin`
- **prototype label**: 이메일 로그인
- **app component**: `AuthV1` (ROUTES `app`)
- **web component**: `WebV5` (ROUTES `web`)
- **vue file**: `frontend/src/features/auth/pages/EmailLoginPage.vue` ✅
- **route**: `/auth/login` (`name: auth-login`)
- **transitions**:
  - → [home](main.md#home) — 로그인 성공 · `is_onboarded=true`
  - → [onboard](#onboard) — 로그인 성공 · `is_onboarded=false`
  - → [authForgot1](#authForgot1) — "비밀번호 찾기" 링크 (`name: auth-forgot`)
  - → [authSignup](#authSignup) — "회원가입 →" 버튼 → `/auth/signup`
  - 카카오 authorize — "K · 카카오로 계속" → `redirectToKakaoAuthorize()` (외부 kauth, 콜백 처리는 [auth](#auth) 참조)
  - (프로토타입 ROUTES `to`: `home` · `authForgot1` — `authSignup` · `onboard` · 카카오 전이는 구현에서 추가됨)
- **behavior**: email·password `Input` → 로그인 `Button`. 둘 중 하나라도 비면 `canSubmit=false`로 버튼 비활성(제출 차단). 제출 시 `submitting` 가드로 중복 차단, `POST /auth/email/login`(`authService.postEmailLogin`) → `auth.login(data)` 토큰 저장 → `data.is_onboarded` 분기(`/home` | `/onboard`). 401 → "이메일 또는 비밀번호가 맞지 않습니다.", 그 외 실패 → "로그인에 실패했습니다. 잠시 후 다시 시도해주세요." 인라인(password `Input` `:error`). 카카오 secondary 버튼 → `redirectToKakaoAuthorize()`.
- **QA TODO**:
  - 빈 값 에러 ✅ — email·password 중 하나라도 비면 버튼 비활성으로 제출 차단(인라인 에러 대신 비활성, 가입 STEP1과 동일 패턴)
  - 네트워크 오류 ✅ — 응답 미수신·5xx 시 "로그인에 실패했습니다. 잠시 후 다시 시도해주세요." 인라인 표시, 화면 잔류
  - 로딩 상태 ✅ — 제출 중 `Button` loading + `submitting` 가드로 중복 제출 차단
- **구조 요약** (추출 `docs/prototype/structure/authLogin.json` · 캡처 `captures/authLogin-{app,web}.png`):
  - **app 아웃라인**: 상태바(`9:41`) → 로고 `냠냠` → 서브카피 "오늘의 한 끼, 기록해보세요" → `이메일` 라벨 / `your@email.com` → `비밀번호` 라벨 / `••••` → **로그인** → `비밀번호 찾기` | `회원가입 →` → "또는" 구분선 → **카카오로 계속**.
  - **web 아웃라인**: 좌측 다크 히어로(`냠냠` · `TODAY · MAY 15` · "찍어두면 레시피가 됩니다" · 썸네일 3 · `NYAMNYAM · 2026`) + 우측 패널("다시 오셨네요" → **카카오로 계속**(상단) → "또는 이메일로" 구분선 → 이메일 / 비밀번호 → `로그인 상태 유지` 체크 → **로그인 →** → "처음이신가요? 3분만에 가입하기").
  - **인터랙티브(tap · `cursor:pointer`)**: app 4 — 로그인 / 비밀번호 찾기 / 회원가입 → / 카카오로 계속. web 4 — 카카오로 계속 / 비밀번호 찾기 / 로그인 → / 3분만에 가입하기. (와이어프레임이라 입력 필드는 시맨틱 `input`이 아닌 표시용 `div` → a11y 읽기순서로 포착.)
- **구현 매핑**:
  - **가져갈 영역**: 로그인 폼 — 이메일·비밀번호 `Input` + 로그인 `Button`(primary) + 비밀번호 찾기/회원가입 링크 + 카카오 `Button`(secondary).
  - **frontend 경로**: 뷰 `frontend/src/features/auth/pages/EmailLoginPage.vue` · API `features/auth/api.ts`(`postEmailLogin`) · 스토어 `features/auth/store.ts`(`login`) · 카카오 `features/auth/kakao.ts`(`redirectToKakaoAuthorize`) · 컴포넌트 `shared/design-system`(`Input` · `Button`).
  - **프로토타입 대비 델타**:
    - 비시맨틱 `div` 목업 → 구현은 시맨틱 `<form novalidate>` + design-system `Input`/`Button`.
    - **웹 split 레이아웃 미구현**: 프로토타입 web은 좌측 히어로 + 우측 패널이나, 현 `EmailLoginPage.vue`는 `md:` 분기 없는 단일 반응형 컬럼(`max-w-screen-md` 중앙)로 app/web 공용 → 좌측 히어로·웹 전용 구성 미반영.
    - **카카오 순서**: 프로토타입 web은 카카오 먼저, app은 카카오 마지막 → 구현은 app 순서(카카오 마지막) 채택.
    - **"로그인 상태 유지" 체크박스**: 프로토타입 web에만 존재, 구현엔 없음.

---
