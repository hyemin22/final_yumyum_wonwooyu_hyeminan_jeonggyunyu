# 페이지 명세 — AUTH · 진입

기반 프로토타입: `docs/prototype/f5-standalone.html` (런타임 SPA)

> **작성 상태.** Auth 그룹 8화면 전부 작성 완료(Step 4 그룹 루프 1/6 — `auth` · `authLogin` · `authForgot1` · `authForgot2` · `authSignup` · `onboard` · `onboard2` · `onboard3`). 각 블록 = 9불릿 스키마 + 구조 요약 · 구현 매핑 2항목. 반영 모드(실동작/모킹)는 §2 FE/BE 컬럼 + 실 BE 컨트롤러 확인 기준. 진행 추적은 `_structure-rebuild-plan.md` §6.2.
>
> **권위 재정렬(2026-06-23).** 본 명세의 **설계 권위 = F5 캡처(`captures/<id>-{app,web}.png`) + 구조(`structure/<id>.json`)**다. 각 화면의 **프로토타입 대비 델타는 "현 구현이 정답"이 아니라 캡처에 맞춰야 할 정합 대상(구현 갭)**으로 읽으며 `[LAYOUT]`/`[VISUAL]`/`[FUNCTIONAL]`/`[COSMETIC]`/`[PLANNED]` 태그로 분류한다. **단 `[IMPROVE]` 항목은 보안·시맨틱 의도적 개선이라 보존(역행 금지)** — `## 보존 목록` 참조. **인벤토리 권위**(어떤 화면이 존재하나 = `window.ROUTES`)와 **반영 모드**(`실동작|모킹|미구현`, 현 코드 상태의 사실 진술)는 본 재정렬과 무관. 정합 구현은 이슈 #41~#45 추적, **이번 변경은 문서만(코드 0)**.

## 프로토타입 진입 방법

1. `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).
4. 기계 추출 근거 — 구조: `node docs/prototype/extract-structure.mjs <id>` → `docs/prototype/structure/<id>.json`(아웃라인·인터랙티브·a11y) · 캡처: `node docs/prototype/capture-screens.mjs <id>` → `docs/design-pages-spec/captures/<id>-{app,web}.png`. 레지스트리 권위는 `structure/_routes.json`(`{ id, group, label, app, web, to }`).

## 카테고리 공통 규약

- 이메일 가입 중복 차단: `UNIQUE(provider, email)` — 중복 시 409 응답.
- USER 1:N AUTH_IDENTITY 구조. 카카오·이메일 계정 동등.
- 인증 토큰 보유 시 `/home` 으로 리다이렉트 (진입 화면에서 확인).

---

### auth — 진입 시작 화면

- **prototype.id**: `auth`
- **prototype label**: 진입 (시작 화면)
- **app component**: `AuthV2` (ROUTES `app`)
- **web component**: `WebV5` (ROUTES `web`)
- **vue file**: `frontend/src/features/auth/pages/IntroPage.vue` ✅ · 콜백 `frontend/src/features/auth/pages/KakaoCallbackPage.vue` ✅
- **route**: `/` (`name: intro`) · 콜백 `/auth/kakao/callback` (`name: auth-kakao-callback`)
- **transitions**:
  - → [authLogin](#authlogin) — "이메일로 로그인" → `/auth/login`
  - → [authSignup](#authsignup) — "회원이 아니신가요? 가입하기 →" → `/auth/signup`
  - 카카오 authorize — "K · 카카오로 계속" → `redirectToKakaoAuthorize()` (외부 kauth, state 발급) → 콜백 `/auth/kakao/callback`
  - → [home](main.md#home) | [onboard](#onboard) — 콜백에서 `POST /auth/kakao` 교환 성공 → `is_onboarded` 분기(`/home` | `/onboard`)
  - 토큰 보유 시 `/home` 리다이렉트 — 라우터 guard(`router/guard.ts`) 담당, 이 화면 밖
  - (프로토타입 ROUTES `to`: `authLogin` · `authSignup` · `home`)
- **behavior**: 첫 진입 화면. 카카오 `Button`(primary, "K · 카카오로 계속") → `redirectToKakaoAuthorize()`(`kakao.ts`: `VITE_KAKAO_CLIENT_ID` 확인, `crypto.randomUUID()` state를 `sessionStorage`에 저장 후 kauth authorize redirect). 이메일 `Button`(secondary) → `/auth/login`. "가입하기 →" 텍스트 링크 → `/auth/signup`. `todayBadge`는 `Intl`('TODAY · MON D'). 콜백(`KakaoCallbackPage`): `onMounted`에서 query(`code`·`error`·`state`) 검사 — `error=access_denied` → "카카오 로그인이 취소되었습니다."; code 없음·`consumeKakaoState()` 불일치(login CSRF 방어) → "잘못된 접근입니다…"; `replaceState`로 1회용 code를 URL에서 제거한 뒤 `POST /auth/kakao { code, redirect_uri }` 교환 → 실패 시 "카카오 로그인에 실패했습니다…"; 성공 시 `auth.login(data, true)` → `router.replace(is_onboarded ? '/home' : '/onboard')`(토큰 저장 후 내비 실패가 "로그인 실패"로 표시되지 않게 try 밖에서, replace로 콜백 URL 히스토리 미잔류). `remember=true` 고정으로 소셜 로그인도 localStorage 영속.
- **QA TODO**:
  - 카카오 오류 상태 ✅ — 동의 취소(`?error=access_denied`)·code 없는 직접 진입·state 불일치(외부 주입 URL)·교환 4xx/5xx 각각 에러 UI. "다시 시도"=authorize 재시작(1회용 code 재전송 금지), "처음으로"=`/` 복귀
  - 로딩 인디케이터 ✅ — 콜백이 code 교환 중 "카카오 로그인 중…" 표시
  - 토큰 만료 처리 — http 인터셉터(refresh 회전)·guard 전담, 이 화면 범위 밖
- **구조 요약** (추출 `docs/prototype/structure/auth.json` · 캡처 `captures/auth-{app,web}.png`):
  - **app 아웃라인**: 상태바(`9:41`) → 배경 일러스트(풀블리드) → "오늘 뭐 먹었지?" / "찍기만 해도 영양분석부터 레시피까지" → **K 카카오로 계속** → **✉ 이메일로 계속** → "이미 계정이 있나요? `로그인`".
  - **web 아웃라인**: 브라우저 크롬(`🔒 nyamnyam.app/login`) → 좌측 다크 히어로(`냠냠` · `TODAY · MAY 15` · "찍어두면 레시피가 됩니다" · 카피 · 썸네일 3 · `NYAMNYAM · 2026`) + 우측 패널("다시 오셨네요" → **K 카카오로 계속** → "또는 이메일로" → 이메일 / 비밀번호(`비밀번호 찾기`) → `✓ 로그인 상태 유지` → **로그인 →** → "처음이신가요? `3분만에 가입하기`"). = `WebV5`, [authLogin](#authlogin) web과 동일 화면.
  - **인터랙티브(tap · `cursor:pointer`)**: app 3 — 카카오로 계속 / 이메일로 계속 / 로그인. web 4 — 카카오로 계속 / 비밀번호 찾기 / 로그인 → / 3분만에 가입하기.
- **구현 매핑**:
  - **가져갈 영역**: 진입 CTA — 카카오 `Button`(primary) + 이메일 로그인 `Button`(secondary) + 가입 텍스트 링크. 콜백 처리(code 교환·state 대조).
  - **frontend 경로**: 뷰 `IntroPage.vue` · 콜백 `KakaoCallbackPage.vue` · 카카오 `features/auth/kakao.ts`(`redirectToKakaoAuthorize` · `getKakaoRedirectUri` · `consumeKakaoState`) · API `features/auth/api.ts`(`postKakaoLogin`) · 스토어 `features/auth/store.ts`(`login`) · 컴포넌트 `shared/design-system`(`Button`).
  - **프로토타입 대비 델타**:
    - [VISUAL] 배경 일러스트(풀블리드) 미구현 → 로고 타일("n") + 텍스트 카피.
    - [LAYOUT] **웹 split 레이아웃 미구현**: 캡처 web `auth`=`WebV5`=로그인 split 화면(진입·로그인이 web에서 동일), 현 구현은 `/`(IntroPage)와 `/auth/login`(EmailLoginPage)을 분리하고 둘 다 단일 반응형 컬럼 — 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [FUNCTIONAL] **진입 CTA 구성** — 캡처 app = 카카오 / 이메일로 계속 / "이미 계정이 있나요? `로그인`"(→ 로그인), 현 구현은 카카오 / 이메일로 로그인 / "회원이 아니신가요? `가입하기 →`"(→ 가입), 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [FUNCTIONAL] 토큰 보유 시 `/home` 리다이렉트는 라우터 guard 담당(IntroPage엔 없음).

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
- **behavior**: email·password `Input` → 로그인 `Button`. 둘 중 하나라도 비면 `canSubmit=false`로 버튼 비활성(제출 차단). 제출 시 `submitting` 가드로 중복 차단, `POST /auth/email/login`(`authService.postEmailLogin`) → `auth.login(data, remember)` 토큰 저장 → `data.is_onboarded` 분기(`/home` | `/onboard`). `remember`는 웹 체크박스(캡처 기준 기본 체크=`ref(true)`)로 제어 — 웹에서 해제 시 sessionStorage, 모바일은 체크박스 `hidden`이라 기본값 `true`로 항상 localStorage 영속. 401 → "이메일 또는 비밀번호가 맞지 않습니다.", 그 외 실패 → "로그인에 실패했습니다. 잠시 후 다시 시도해주세요." 인라인(password `Input` `:error`). 카카오 secondary 버튼 → `redirectToKakaoAuthorize()`.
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
    - [IMPROVE] 비시맨틱 `div` 목업 → 구현은 시맨틱 `<form novalidate>` + design-system `Input`/`Button`.
    - [LAYOUT] **웹 split 레이아웃 미구현**: 캡처 web은 좌측 히어로 + 우측 패널, 현 `EmailLoginPage.vue`는 `md:` 분기 없는 단일 반응형 컬럼(`max-w-screen-md` 중앙)로 app/web 공용 → 좌측 히어로·웹 전용 구성 미반영 — 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [COSMETIC] **카카오 순서** — 캡처 web = 카카오 먼저, 현 구현은 app 순서(카카오 마지막), 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [FUNCTIONAL] **"로그인 상태 유지" 체크박스** — 캡처 web에 명시, 현 구현엔 없음, 캡처 기준 정합 필요(이슈 #41~#45 추적).

---

### authForgot1 — 비밀번호 찾기 (이메일)

- **prototype.id**: `authForgot1`
- **prototype label**: └ 비밀번호 찾기 (이메일)
- **app component**: `AuthForgotV1` (ROUTES `app`)
- **web component**: `WebAuthForgotV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/auth/pages/EmailForgotPage.vue` ✅
- **route**: `/auth/forgot` (`name: auth-forgot`)
- **transitions**:
  - → [authLogin](#authlogin) — "← 로그인으로 돌아가기" (`name: auth-login`)
  - 자동 라우팅 없음 — 재설정 토큰은 메일 링크로만 전달(성공 시 인라인 안내 후 잔류)
- **behavior**: email `Input` → "재설정 링크 보내기" `Button`. `canSubmit` = email `trim().length > 0`, 제출 시 `submitting` 가드. `POST /auth/password/forgot`(`authService.postPasswordForgot`). **열거 방지 계약**: 미존재 이메일도 204 → 성공/실패 분기 없이 항상 동일 안내. 성공 → `sent=true`, 인라인 "입력하신 이메일로 재설정 링크를 보냈습니다. 메일함을 확인해 주세요." + ← 로그인으로 돌아가기. 실패(4xx/5xx·네트워크) → "요청에 실패했습니다. 잠시 후 다시 시도해 주세요." 인라인(email `Input` `:error`), 화면 잔류.
- **QA TODO**:
  - 빈 값 처리 ✅ — email 비면 버튼 비활성
  - 열거 방지 ✅ — 미존재 이메일도 동일 안내(204 계약)
  - 네트워크/서버 오류 ✅ — 인라인 에러, 화면 잔류
  - **반영=모킹** — BE `/auth/password/forgot` 미구현(§2 BE☐, `AuthController`에 없음). FE는 실 엔드포인트 호출 코드 보유, BE 연결 시 동작.
- **구조 요약** (추출 `docs/prototype/structure/authForgot1.json` · 캡처 `captures/authForgot1-{app,web}.png`):
  - **app 아웃라인**: 상태바 → `← 로그인으로` → "비밀번호를 잊으셨나요?" → "가입할 때 사용한 이메일을 입력하시면 재설정 링크를 보내드려요" → 이메일 / `your@email.com` → **재설정 링크 받기** → "카카오로 가입했나요? `카카오로 로그인`".
  - **web 아웃라인**: 좌측 히어로(`냠냠` · `ACCOUNT · RECOVERY` · "비밀번호를 잊으셨나요?" · 카피 · `NYAMNYAM · 2026`) + 우측 패널(`← 로그인으로` · "비밀번호 찾기" · 이메일 · **재설정 링크 받기** · "카카오로 가입했나요? `카카오로 로그인`").
  - **인터랙티브(tap)**: app 2 — ← 로그인으로 / 재설정 링크 받기. web 3 — ← 로그인으로 / 재설정 링크 받기 / 카카오로 로그인.
- **구현 매핑**:
  - **가져갈 영역**: 이메일 입력 폼 — 이메일 `Input` + 발송 `Button` + 로그인 복귀 링크 + (성공) 인라인 안내.
  - **frontend 경로**: 뷰 `EmailForgotPage.vue` · API `features/auth/api.ts`(`postPasswordForgot`) · 컴포넌트 `shared/design-system`(`Input` · `Button`).
  - **프로토타입 대비 델타**:
    - [IMPROVE] 비시맨틱 `div` 목업 → 시맨틱 `<form novalidate>` + design-system `Input`/`Button`.
    - [LAYOUT] 웹 split 레이아웃 미구현(단일 반응형 컬럼) — 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [FUNCTIONAL] "카카오로 가입했나요? `카카오로 로그인`" 링크 미구현(캡처 app·web 모두 존재) — 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [COSMETIC] 버튼 카피 — 캡처 "재설정 링크 받기", 현 구현 "재설정 링크 보내기", 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [IMPROVE] 열거 방지(204 동일 안내) — 구현 추가 보안 처리(프로토타입엔 없음).

---

### authForgot2 — 비밀번호 재설정

- **prototype.id**: `authForgot2`
- **prototype label**: └ 비밀번호 재설정
- **app component**: `AuthForgotV2` (ROUTES `app`)
- **web component**: `WebAuthResetV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/auth/pages/EmailResetPage.vue` ✅
- **route**: `/auth/reset?token=<reset_token>` (`name: auth-reset`) — 토큰은 메일 링크 query로만 진입
- **transitions**:
  - → [authLogin](#authlogin) — 성공 시 `/auth/login`(`name: auth-login`) · "← 로그인으로 돌아가기"
  - 토큰 없음 → 가드 화면(폼 미노출, 로그인 링크만)
- **behavior**: `route.query.token` 전용 → `hasToken` 없으면 "유효하지 않은 접근입니다. 메일로 받은 재설정 링크를 통해 다시 들어와 주세요." + 로그인 링크. 토큰 있으면 새 비밀번호 + 확인 `Input` → "비밀번호 변경" `Button`. 정책(EmailSignupPage 재사용): `password ≥8자`(passwordError), 두 입력 일치(passwordConfirmError). `canSubmit` = `hasToken && len≥8 && 일치`. `POST /auth/password/reset { reset_token, new_password }`(`postPasswordReset`) → push login. `INVALID_RESET_TOKEN`(400, 만료·불일치·사용됨 단일 수렴) → "유효하지 않거나 만료된 링크입니다. 다시 요청해 주세요."; 그 외 → "재설정에 실패했습니다. 잠시 후 다시 시도해 주세요." `submitting` 가드.
- **QA TODO**:
  - 토큰 없는 진입 ✅ — 가드 화면(폼 미노출 + 로그인 복귀)
  - 정책 미충족 ✅ — 8자 미만·확인 불일치 인라인, 버튼 비활성
  - 토큰 무효/만료 ✅ — `INVALID_RESET_TOKEN` 단일 메시지
  - **반영=모킹** — BE `/auth/password/reset` 미구현(§2 BE☐, `AuthController`에 없음). FE는 실 엔드포인트 호출 코드 보유, BE 연결 시 동작.
- **구조 요약** (추출 `docs/prototype/structure/authForgot2.json` · 캡처 `captures/authForgot2-{app,web}.png`):
  - **app 아웃라인**: `← 뒤로` → "✓ 이메일 발송 완료" 배너 → "새 비밀번호를 입력해주세요" → "your@email.com 으로 보낸 링크에서 진입" → 새 비밀번호 / `••••` (8자 이상·영문/숫자 조합) → 비밀번호 확인 → **변경하고 로그인 →**.
  - **web 아웃라인**: 좌측 히어로(`냠냠` · `ACCOUNT · RESET` · "새 비밀번호를 설정해주세요" · "이 링크는 30분 후 만료" · `NYAMNYAM · 2026`) + 우측 패널("새 비밀번호 설정" · `your@email.com` · 새 비밀번호(8자 이상·영문/숫자/특수문자) · "강도: 보통" · 새 비밀번호 확인 · **비밀번호 변경하기** · "링크가 만료됐나요? `다시 요청하기`").
  - **인터랙티브(tap)**: app 1 — 변경하고 로그인 →. web 2 — 비밀번호 변경하기 / 다시 요청하기.
- **구현 매핑**:
  - **가져갈 영역**: 재설정 폼 — 새 비밀번호·확인 `Input` + 변경 `Button` + 토큰 가드 + 로그인 복귀.
  - **frontend 경로**: 뷰 `EmailResetPage.vue` · API `features/auth/api.ts`(`postPasswordReset`) · 에러 `shared/services/http`(`isApiError`·`e.code`) · 컴포넌트 `shared/design-system`(`Input` · `Button`).
  - **프로토타입 대비 델타**:
    - [IMPROVE] 비시맨틱 `div` 목업 → 시맨틱 `<form novalidate>`.
    - [LAYOUT] 웹 split 레이아웃 미구현 — 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [VISUAL] 비밀번호 **강도 미터**("강도: 보통") 미구현(캡처 web 존재) — 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [FUNCTIONAL] "링크가 만료됐나요? `다시 요청하기`" — 캡처에 존재, 현 구현은 토큰 부재 시 가드 메시지 + 로그인 링크로 대체, 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [FUNCTIONAL] 토큰 진입 — 현 구현은 `?token=` query 전용(없으면 가드), 캡처 app은 "✓ 이메일 발송 완료" 맥락 표시, 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [COSMETIC] 정책 카피 — 캡처 app "영문/숫자 조합" · web "영문/숫자/특수문자 조합", 현 구현 "영문·숫자 조합 권장"(helper), 캡처 기준 정합 필요(이슈 #41~#45 추적).

---

### authSignup — 이메일 가입 STEP1

- **prototype.id**: `authSignup`
- **prototype label**: 이메일 가입 STEP1
- **app component**: `AuthV3` (ROUTES `app`)
- **web component**: `WebSignupStep1V1` (ROUTES `web`)
- **vue file**: `frontend/src/features/auth/pages/EmailSignupPage.vue` ✅
- **route**: `/auth/signup` (`name: auth-signup`)
- **transitions**:
  - → [onboard](#onboard) — 가입 성공 · `is_onboarded=false` → `/onboard`
  - → [home](main.md#home) — 가입 성공 · `is_onboarded=true` → `/home`
  - → (뒤로) — "← 뒤로" `router.back()`
  - (프로토타입 ROUTES `to`: `onboard`)
- **behavior**: email·password·password-confirm `Input` → "다음" `Button`. 정책: `password ≥8자`(passwordError), 두 입력 일치(passwordConfirmError). `canSubmit` = `email>0 && len≥8 && 일치`. `POST /auth/email/signup { email, password, agree_terms: true }`(`postEmailSignup`) → `auth.login(data, true)` → `router.push(is_onboarded ? '/home' : '/onboard')`. `remember=true` 고정으로 가입 직후 localStorage 영속. 409 → "이미 사용 중인 이메일입니다."(email `Input` `:error`, `UNIQUE(provider,email)`); 그 외 → "가입에 실패했습니다. 잠시 후 다시 시도해주세요." `submitting` 가드.
- **QA TODO**:
  - 비번 정책 ✅ — 8자 미만·확인 불일치 인라인, 버튼 비활성
  - 중복 이메일 ✅ — 409 → email 인라인(사전 체크 없이 제출 시 검증)
  - 네트워크/서버 오류 ✅ — 일반 에러 인라인
  - **반영=실동작** — `POST /auth/email/signup`(`AuthController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/authSignup.json` · 캡처 `captures/authSignup-{app,web}.png`):
  - **app 아웃라인**: `← 뒤로` → "이메일로 가입하기" → 이메일 / `your@email.com` → 비밀번호 / `••••` (8자 이상·영문/숫자 조합) → 비밀번호 확인 → "`✓` (필수) `서비스 이용약관` 및 `개인정보 처리방침`에 동의합니다" → **가입하고 시작하기 →**.
  - **web 아웃라인**: 헤더(`냠냠` · "이미 계정이 있나요? `로그인`") → wire-scroll: "STEP 1 / 2 · 계정 만들기"(진행바) → "이메일로 시작하기" → 이메일 / 비밀번호 / 확인 → "`✓` (필수) `이용약관` · `개인정보 처리방침` 동의" → **다음 (개인정보 입력) →**.
  - **인터랙티브(tap)**: app 2 — ← 뒤로 / 가입하고 시작하기 →. web 2 — 로그인 / 다음 (개인정보 입력) →.
- **구현 매핑**:
  - **가져갈 영역**: 가입 폼 — 이메일·비밀번호·확인 `Input` + 다음 `Button`(+ 약관 동의).
  - **frontend 경로**: 뷰 `EmailSignupPage.vue` · API `features/auth/api.ts`(`postEmailSignup`) · 스토어 `features/auth/store.ts`(`login`) · 컴포넌트 `shared/design-system`(`Input` · `Button`).
  - **프로토타입 대비 델타**:
    - [IMPROVE] 비시맨틱 `div` 목업 → 시맨틱 `<form novalidate>`.
    - [IMPROVE] **약관 동의 체크박스 UI 미구현**(캡처 app·web 명시 체크박스 + 약관 링크) → 구현은 `agree_terms: true` 하드코딩. ⚠️ **재검토 필요**: 필수 동의 명시 행위 부재 = 법적/UX 리스크(역행 금지 대상이 아닌 별도 판단 대상) — `## 보존 목록` 참조.
    - [FUNCTIONAL] **이메일 중복 사전 체크 미구현** — 캡처에 사전 체크 흐름 암시, 현 구현은 가입 `POST` 직행 후 409 인라인 처리, 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [LAYOUT] 웹 STEP 1/2 진행 표시 미구현(단일 반응형 컬럼) — 캡처 기준 정합 필요(이슈 #41~#45 추적).

---

### onboard — 개인정보 STEP1 (닉네임)

- **prototype.id**: `onboard`
- **prototype label**: 개인정보 STEP1 (닉네임)
- **app component**: `Onboard1` (ROUTES `app`)
- **web component**: `WebOnboardV1` (ROUTES `web`)
- **vue file**: 진입 `frontend/src/features/onboard/pages/OnboardEntryPage.vue` · 앱 STEP1 `frontend/src/features/onboard/pages/app/ProfileStepPage.vue` · 웹 단일 `frontend/src/features/onboard/pages/OnboardWebPage.vue` ✅
- **route**: `/onboard` (`name: onboard`, 진입 분기) · `/onboard/profile` (`name: onboard-profile`, 앱 STEP1)
- **transitions**:
  - 진입 분기(OnboardEntryPage): 데스크톱 → `OnboardWebPage` 렌더 · 모바일 → `/onboard/profile` replace (`useDeviceLayout().isDesktop` + `watchEffect`, 반응형 변경 대응)
  - 앱: → [onboard2](#onboard2) — "다음" → `/onboard/body`
  - 웹: → [home](main.md#home) — "완료" → `/home` (단일 페이지 제출)
- **behavior**:
  - **진입**(OnboardEntryPage): `isDesktop`면 `OnboardWebPage`, 아니면 `router.replace({ name: 'onboard-profile' })`.
  - **앱 STEP1**(ProfileStepPage): 닉네임 `Input` → "다음" `Button`. 정책 2~16자(nicknameError). `submitProfile({ nickname })` → `PATCH /me`(`patchMe`) → `me._applyMePublic` → push `onboard-body`.
  - **웹**(OnboardWebPage): 단일 페이지 — 닉네임 + 신체정보(키/체중/목표체중) + 목표 칼로리·탄단지(비율 %). 신체 valid 시 `POST /me/goal/preview` 300ms 디바운스 자동 prefill(`hasUserEdited`면 덮어쓰기 안 함). `macroError`: 각 1~100·합 100. `submitAll` → `PATCH /me` → `PATCH /me/body` → `PUT /me/goal` → `POST /me/onboarding/complete` → `auth.setOnboarded(true)` → `/home`.
- **QA TODO**:
  - 닉네임 정책 ✅ — 2~16자, 버튼 비활성
  - 웹 preview 실패 ✅ — "AI 추천값을 불러오지 못했어요. 직접 입력해주세요."(직접 입력 폴백)
  - 웹 탄단지 합계 ✅ — 합 100 아니면 에러
  - 제출 실패 ✅ — `detail` 메시지 또는 "저장에 실패했습니다…"
  - **반영=실동작** — `PATCH /me`·`/me/body`·`/me/goal/preview`·`/me/goal`·`/me/onboarding/complete`(`ProfileController`) 전부 실재.
- **구조 요약** (추출 `docs/prototype/structure/onboard.json` · 캡처 `captures/onboard-{app,web}.png`):
  - **app 아웃라인**: 상태바 → 진행 도트(3) → "STEP 1 / 3" → "어떻게 불러드릴까요?" → 닉네임 / `냠냠러` (2-10자·한글/영문/숫자) → **다음 →**.
  - **web 아웃라인**: 헤더(`냠냠` · `로그아웃`) → wire-scroll: "STEP 2 / 2 · 회원가입 거의 끝났어요" → "냠냠을 시작하기 전에" → 닉네임 + 신체정보(키 172cm / 현재 몸무게 68kg / 목표 체중 62kg) + 일일 목표 칼로리(`1,720 kcal` `✎ 클릭하여 수정`) + 탄단지(탄 215g 50% / 단 129g 30% / 지 38g 20%, "그램 ↔ 비율 자동 연동") → `나중에` / **시작하기 →**.
  - **인터랙티브(tap)**: app 1 — 다음 →. web 2 — 나중에 / 시작하기 →.
- **구현 매핑**:
  - **가져갈 영역**: 앱 = 닉네임 단일 폼(STEP1). 웹 = 닉네임+신체+목표 단일 페이지 폼 + AI 추천 preview.
  - **frontend 경로**: 진입 `OnboardEntryPage.vue`(`useDeviceLayout`) · 앱 `app/ProfileStepPage.vue` · 웹 `OnboardWebPage.vue` · 컴포저블 `features/onboard/composables/useOnboarding`(`submitProfile`·`submitAll`) · API `features/me/api`(`patchMe`·`patchBody`·`putGoal`·`postGoalPreview`) · me 스토어 `completeOnboarding` · 컴포넌트 `shared/design-system`(`Input` · `Button`).
  - **프로토타입 대비 델타**:
    - [COSMETIC] 닉네임 길이 — 캡처 2-10자, 현 구현 2~16자, 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [FUNCTIONAL] 웹 — 캡처는 "`나중에`"(skip) + 탄단지 **그램↔비율 자동연동**(그램·비율 동시), 현 구현은 skip 없음·**비율(%)만**(신체정보 입력 시 AI preview 디바운스 자동 채움으로 대체), 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [LAYOUT] 웹 STEP 진행 라벨("STEP 2/2") 미표기 — 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [FUNCTIONAL] 앱/웹 분기는 자동(`useDeviceLayout`) — 캡처엔 명시 분기 없음.

---

### onboard2 — 앱 STEP 2 (신체정보) 📱

- **prototype.id**: `onboard2`
- **prototype label**: └ 앱 STEP 2 (신체정보)
- **app component**: `Onboard2` (ROUTES `app`)
- **web component**: _(앱 전용 — `appWeb.web=false`)_
- **vue file**: `frontend/src/features/onboard/pages/app/BodyStepPage.vue` ✅
- **route**: `/onboard/body` (`name: onboard-body`)
- **transitions**:
  - → [onboard3](#onboard3) — "다음" → `/onboard/goal` (preview를 `sessionStorage`로 전달)
  - → [onboard](#onboard) — "← 뒤로" `router.back()`
- **behavior**: 키·현재체중·목표체중 `Input`(me 스토어 prefill: `me.heightCm`·`weightKg`·`targetWeightKg`). `canSubmit` = 세 값 모두 `>0`. `submitBody` → `PATCH /me/body`(`patchBody`) → `me._applyMePublic` → `POST /me/goal/preview` → preview 반환. `sessionStorage.setItem('onboard_preview', JSON)` 저장 → push `onboard-goal`. 실패 → `detail` 또는 "저장에 실패했습니다…". 웹 없음(웹은 OnboardWebPage 단일 페이지에 통합).
- **QA TODO**:
  - 입력 검증 ✅ — 세 값 양수, 버튼 비활성
  - prefill ✅ — me 스토어 기존 값 채움
  - 제출 실패 ✅ — `detail`/일반 에러 인라인
  - **반영=실동작** — `PATCH /me/body`·`POST /me/goal/preview`(`ProfileController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/onboard2.json` · 캡처 `captures/onboard2-app.png` · 📱 앱 전용):
  - **app 아웃라인**: 진행 도트(3) → "STEP 2 / 3" → "기본 정보를 알려주세요" → "목표 칼로리를 계산하기 위해 필요해요" → 키(`172` `cm`) → 현재 몸무게(`68` `kg`) → 목표 체중(`62` `kg`) → `← 이전` / **다음 →**.
  - **인터랙티브(tap)**: app 2 — ← 이전 / 다음 →.
- **구현 매핑**:
  - **가져갈 영역**: 신체정보 입력 폼 — 키·현재체중·목표체중 `Input` + 이전/다음.
  - **frontend 경로**: 뷰 `app/BodyStepPage.vue` · 컴포저블 `useOnboarding`(`submitBody`) · API `features/me/api`(`patchBody`·`postGoalPreview`) · me 스토어 prefill · 컴포넌트 `shared/design-system`(`Input` · `Button`).
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **cm/kg 단위 토글 미구현** — 캡처에 단위 전환 UI 암시, 현 구현은 고정 단위 라벨("키 (cm)") `type="number"` `Input`, 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [FUNCTIONAL] "← 이전"은 `router.back()`(전 단계 ProfileStep).
    - [FUNCTIONAL] STEP2→STEP3 preview 전달은 `sessionStorage('onboard_preview')`.

---

### onboard3 — 앱 STEP 3 (목표) 📱

- **prototype.id**: `onboard3`
- **prototype label**: └ 앱 STEP 3 (목표)
- **app component**: `Onboard3` (ROUTES `app`)
- **web component**: _(앱 전용 — `appWeb.web=false`)_
- **vue file**: `frontend/src/features/onboard/pages/app/GoalStepPage.vue` ✅
- **route**: `/onboard/goal` (`name: onboard-goal`)
- **transitions**:
  - → [home](main.md#home) — "완료" → 제출 성공 후 `/home`
  - → [onboard2](#onboard2) — "← 뒤로" `router.back()`
- **behavior**: `onMounted`에서 `sessionStorage('onboard_preview')` 파싱 → `targetKcal`·carb/protein/fat % prefill(파싱 실패 시 조용히 기본값 50/25/25). `targetKcal` + 탄단지 % `Input`. `macroError`: 각 1~100·합 100. `canSubmit` = `kcal>0 && !macroError`. `submitGoal` → `PUT /me/goal`(`putGoal`) → `me._applyMePublic` → `POST /me/onboarding/complete` → `auth.setOnboarded(true)` → `sessionStorage` 제거 → push `/home`. 실패 → `detail` 또는 "저장에 실패했습니다…". 웹 없음.
- **QA TODO**:
  - preview prefill ✅ — `sessionStorage` 값으로 채움(파싱 실패 시 기본값)
  - 탄단지 합계 ✅ — 합 100 아니면 에러
  - 제출 실패 ✅ — `detail`/일반 에러 인라인
  - **반영=실동작** — `PUT /me/goal`·`POST /me/onboarding/complete`(`ProfileController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/onboard3.json` · 캡처 `captures/onboard3-app.png` · 📱 앱 전용):
  - **app 아웃라인**: 진행 도트(3) → "STEP 3 / 3" → "추천 목표예요" → "172cm · 68→62kg 기준 · 필드를 탭해 직접 수정" → 일일 목표 칼로리(`1,720 kcal` `✎ 탭하여 수정`) → 탄단지(탄 215g 50% / 단 129g 30% / 지 38g 20%, "그램 ↔ 비율 자동 연동") → `← 이전` / **시작하기 →**.
  - **인터랙티브(tap)**: app 2 — ← 이전 / 시작하기 →.
- **구현 매핑**:
  - **가져갈 영역**: 목표 칼로리·탄단지 입력 폼 — kcal `Input` + 탄단지 % `Input` + 이전/완료.
  - **frontend 경로**: 뷰 `app/GoalStepPage.vue` · 컴포저블 `useOnboarding`(`submitGoal`) · API `features/me/api`(`putGoal`) · me 스토어 `completeOnboarding` · auth 스토어 `setOnboarded` · 컴포넌트 `shared/design-system`(`Input` · `Button`).
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] 탄단지 **그램 표시 + 그램↔비율 자동연동 미구현** — 현 구현은 비율(%)만(합 100 검증), 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [FUNCTIONAL] kcal — 캡처 "`✎ 탭하여 수정`"(인플레이스), 현 구현 `type="number"` `Input`, 캡처 기준 정합 필요(이슈 #41~#45 추적).
    - [FUNCTIONAL] preview prefill은 `sessionStorage('onboard_preview')`(STEP2 전달); 누락/파싱 실패 시 기본값(50/25/25).

---

## 보존 목록 — IMPROVE 역행 금지 (에픽 #41 권위)

auth 그룹 IMPROVE 3건. 이 항목들은 **설계·법적·보안 의도가 있어 캡처 기준 역구현 금지**. 각 델타 불릿에 `[IMPROVE]` 태그 + 근거 verbatim 유지.

| 번호 | 화면 | 내용 | 비고 |
|------|------|------|------|
| ① | authLogin · authForgot1 · authForgot2 · authSignup | 비시맨틱 `div` 목업 → 시맨틱 `<form novalidate>` + design-system `Input`/`Button` | 시맨틱·접근성 개선, 역행 금지 |
| ② | authForgot1 | 열거 방지(204 동일 안내) — 구현 추가 보안 처리(프로토타입엔 없음) | 보안 개선, 역행 금지 |
| ⑧ | authSignup | 약관 동의 체크박스 UI 미구현 → `agree_terms: true` 하드코딩 | ⚠️ **재검토 필요**: 필수 동의 명시 행위 부재 = 법적/UX 리스크. 역행 금지 목록 포함이나 별도 판단 대상 — 체크박스를 통한 명시적 동의 취득 권장 |
