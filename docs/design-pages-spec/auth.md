# 페이지 명세 — AUTH · 진입

기반 프로토타입: `docs/prototype/f5-standalone.html`

## 프로토타입 진입 방법

1. `docs/prototype/f5-standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).

## 카테고리 공통 규약

- 이메일 가입 중복 차단: `UNIQUE(provider, email)` — 중복 시 409 응답.
- USER 1:N AUTH_IDENTITY 구조. 카카오·이메일 계정 동등.
- 인증 토큰 보유 시 `/home` 으로 리다이렉트 (진입 화면에서 확인).

---

### auth — 진입 시작 화면

- **prototype.id**: `auth`
- **prototype label**: 진입 (시작 화면)
- **app component**: `AuthV2`
- **web component**: `WebV5`
- **vue file**: `frontend/src/features/auth/pages/IntroPage.vue` ✅ · 콜백 `frontend/src/features/auth/pages/KakaoCallbackPage.vue` ✅
- **route**: `/` (콜백 `/auth/kakao/callback`)
- **transitions**:
  - → [authLogin](#authLogin) — 이메일 로그인 텍스트 링크
  - → [authSignup](#authSignup) — 이메일 가입 텍스트 링크
  - → [home](main.md#home) — 카카오로 계속: kauth.kakao.com authorize → `/auth/kakao/callback` → `/home` (온보딩 미완료면 [onboard](#onboard))
- **behavior**: 첫 진입: 카카오 로그인 CTA(primary), 이메일 로그인/가입 텍스트 링크. 인증 토큰 보유 시 `/home` 으로 리다이렉트. 카카오 CTA → kauth authorize redirect(`features/auth/kakao.ts`, state 발급), 콜백에서 state 대조(login CSRF 방어) 후 `POST /auth/kakao { code, redirect_uri }` → 토큰 저장 → `is_onboarded` 분기.
- **QA TODO**:
  - 카카오 오류 상태 ✅ — 동의 취소(`?error=access_denied`)·code 없는 직접 진입·state 불일치(외부 주입 URL)·백엔드 4xx/5xx 각각 에러 UI. "다시 시도"=authorize 재시작(code는 1회용이라 재전송 금지), "처음으로"=`/` 복귀
  - 로딩 인디케이터 ✅ — 콜백 페이지가 code 교환 중 표시
  - 토큰 만료 처리 — http 인터셉터(refresh 회전)·guard 전담, 이 화면 범위 밖

---

### authLogin — 이메일 로그인

- **prototype.id**: `authLogin`
- **prototype label**: 이메일 로그인
- **app component**: `AuthV1`
- **web component**: `WebV5`
- **vue file**: `frontend/src/features/auth/pages/EmailLoginPage.vue` ✅
- **route**: `/auth/login`
- **transitions**:
  - → [home](main.md#home) — 로그인 성공
  - → [authForgot1](#authForgot1) — 비밀번호 찾기 링크
- **behavior**: email·password Input → 로그인 Button. 빈 값이면 버튼 비활성(제출 차단). `POST /auth/email/login` → 토큰 저장 → `is_onboarded` 분기(`/home` 또는 `/onboard`). 401 → "이메일 또는 비밀번호가 맞지 않습니다".
- **QA TODO**:
  - 빈 값 에러 ✅ — email·password 중 하나라도 비면 버튼 비활성로 제출 차단(인라인 에러 대신 비활성 처리, 가입 STEP1과 동일 패턴)
  - 네트워크 오류 ✅ — 응답 미수신·5xx 시 "로그인에 실패했습니다. 잠시 후 다시 시도해주세요." 인라인 표시, 화면 잔류
  - 로딩 상태 ✅ — 제출 중 Button loading + submitting 가드로 중복 제출 차단

---

### authForgot1 — 비밀번호 찾기 (이메일)

- **prototype.id**: `authForgot1`
- **prototype label**: └ 비밀번호 찾기 (이메일)
- **app component**: `AuthForgotV1`
- **web component**: `WebAuthForgotV1`
- **vue file**: `frontend/src/features/auth/pages/EmailForgotPage.vue` ✅
- **route**: `/auth/forgot`
- **behavior**: email 입력 → 발송 Button. 성공 시 인라인 '메일 확인' 안내(자동 이동 없음, 메일의 재설정 링크로 진입).
- **QA TODO**: (페이지 PR 에서 채움)

---

### authForgot2 — 비밀번호 재설정

- **prototype.id**: `authForgot2`
- **prototype label**: └ 비밀번호 재설정
- **app component**: `AuthForgotV2`
- **web component**: `WebAuthResetV1`
- **vue file**: `frontend/src/features/auth/pages/EmailResetPage.vue` ✅
- **route**: `/auth/reset`
- **behavior**: 새 비번 + 확인 Input → 변경 Button. 정책 미충족 시 인라인 에러. 성공 시 로그인으로.
- **QA TODO**: (페이지 PR 에서 채움)

---

### authSignup — 이메일 가입 STEP1

- **prototype.id**: `authSignup`
- **prototype label**: 이메일 가입 STEP1
- **app component**: `AuthV3`
- **web component**: `WebSignupStep1V1`
- **vue file**: `frontend/src/features/auth/pages/EmailSignupPage.vue` ✅
- **route**: `/auth/signup`
- **transitions**:
  - → [onboard](#onboard) — 다음 (이메일 중복 사전 체크 후)
- **behavior**: email·password·password-confirm Input → 다음 Button. 동일 이메일은 `UNIQUE(provider,email)` 로 409. 다음 단계 진입 전에 이메일 중복 사전 체크.
- **QA TODO**: (페이지 PR 에서 채움 — 비번 정책 에러, 중복 이메일 에러, 확인 불일치 에러)

---

### onboard — 개인정보 STEP1 (닉네임)

- **prototype.id**: `onboard`
- **prototype label**: 개인정보 STEP1 (닉네임)
- **app component**: `Onboard1`
- **web component**: `WebOnboardV1`
- **vue file**: 앱 `frontend/src/features/onboard/pages/app/ProfileStepPage.vue` · 웹 `frontend/src/features/onboard/pages/OnboardWebPage.vue` (`/onboard` 진입 분기: `OnboardEntryPage.vue`) ✅
- **route**: `/onboard` (진입·웹) · `/onboard/profile` (앱)
- **behavior**: 닉네임 Input → 다음 Button. 앱에선 STEP2/STEP3가 이어지고, 웹에선 곧장 홈으로.
- **QA TODO**: (페이지 PR 에서 채움)

---

### onboard2 — 앱 STEP 2 (신체정보) 📱

- **prototype.id**: `onboard2`
- **prototype label**: └ 앱 STEP 2 (신체정보)
- **app component**: `Onboard2`
- **web component**: _(앱 전용)_
- **vue file**: `frontend/src/features/onboard/pages/app/BodyStepPage.vue` ✅
- **route**: `/onboard/body`
- **behavior**: 키·체중·생년 입력. 단위 토글(cm/kg). 웹에는 없음(웹은 가입 후 홈에서 설정으로 유도).
- **QA TODO**: (페이지 PR 에서 채움)

---

### onboard3 — 앱 STEP 3 (목표) 📱

- **prototype.id**: `onboard3`
- **prototype label**: └ 앱 STEP 3 (목표)
- **app component**: `Onboard3`
- **web component**: _(앱 전용)_
- **vue file**: `frontend/src/features/onboard/pages/app/GoalStepPage.vue` ✅
- **route**: `/onboard/goal`
- **behavior**: 목표 칼로리 슬라이더 + 활동량 칩. 완료 시 토큰 발급 후 `/home`.
- **QA TODO**: (페이지 PR 에서 채움)
