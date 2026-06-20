# 페이지 명세 — 마이 · 허브/설정

기반 프로토타입: `docs/prototype/f5-standalone.html` (런타임 SPA)

> **작성 상태.** 마이 그룹 24화면 중 **마이① settings 9화면** 작성 완료(Step 4 그룹 루프 4/6 — `mypage` · `settings` · `setAccount` · `setPassword` · `setLinked` · `setGoal` · `setExport` · `setTerms` · `setPrivacy`). 마이② 영상·스토리 15화면(`photos` … `shareSheet`)은 후속 세션에서 이 파일에 이어쓴다. 각 블록 = 9불릿 스키마 + 구조 요약 · 구현 매핑 2항목. 반영 모드(실동작/모킹)는 §2 FE/BE 컬럼 + 실 BE 컨트롤러 확인 기준. 진행 추적은 `_structure-rebuild-plan.md` §6.2.

## 프로토타입 진입 방법

1. `docs/prototype/f5-standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).
4. 기계 추출 근거 — 구조: `node docs/prototype/extract-structure.mjs <id>` → `docs/prototype/structure/<id>.json`(아웃라인·인터랙티브·a11y) · 캡처: `node docs/prototype/capture-screens.mjs <id>` → `docs/design-pages-spec/captures/<id>-{app,web}.png`. 레지스트리 권위는 `structure/_routes.json`(`{ id, group, label, app, web, to }`).

## 카테고리 공통 규약

- **앱 셸**: 영속 헤더 + 하단 TabBar(`frontend/src/layouts/AppLayout.vue`). `/me`(마이 허브)는 **탭 화면**(`meta.chrome` + `variant:'home'` + `tab:'mypage'`, title "마이"). 설정 서브 페이지(`/me/settings`·`/account`·`/goal`·`/password`)는 **back 크롬**(`variant:'back'`, 탭바 없음, back=`router.back()`).
- **마이 store 수화(공통)**: 진입 전 전역 가드가 `GET /me`로 `useMeStore`를 수화하므로(`features/me/store.ts`), 마이 화면들은 추가 fetch 없이 store ref(`nickname`·`avatarUrl`·`heightCm`·`targetKcal` 등)만 읽는다.
- **웹 split/전용 레이아웃(공통 델타)**: 프로토타입 web은 좌측 글로벌 nav(로고·홈/레시피/추천·검색·끼니/영상/스토리 액션) + 우측 패널 + 브레드크럼(`마이 › 설정 › …`) 구성. 현 구현의 글로벌 web 바는 `AppLayout`이 제공하고, **브레드크럼은 미구현**. `mypage`만 페이지 자체에 `md:` 분기 전용 web 레이아웃(좌 사이드바 + 본문)을 둔다 — 설정 서브 4페이지는 **단일 반응형 컬럼**(`max-w-screen-sm`/`md:max-w-screen-xl` 폭만 조절, 앱/웹 공용). 화면별 델타에서 재언급.
- **저장 레시피**: `saved_recipes` 테이블, 토글 방식(`saved` 화면 — 마이②).
- **영상 가져오기 ASYNC 패턴**: `POST /videos/import` → `{ id, status }` 즉시 반환 후 `.../status` 폴링(1.5~2초). 세부 진행 단계는 캐시 휘발성 표시(`importVideo*` — 마이②).
- **반영 모드 기준**: §2 FE/BE 컬럼 + 실 BE 컨트롤러(`ProfileController`·`StatisticsController`/`StatisticsStatsController`·`AuthController`) 확인. 둘 다 동작이면 실동작, 그 외 모킹/미구현. **설정 그룹 실 BE 표면**: `ProfileController`에 `GET /me`·`PATCH /me`·`PATCH /me/body`·`POST /me/goal/preview`·`PUT /me/goal`·`POST /me/avatar`·`DELETE /me` 존재. **비밀번호 변경·연결계정·데이터 내보내기·약관/개인정보 문서 엔드포인트는 부재**(§5 BE wiring 범위 외).

---

### mypage — 월간 통계 (마이 허브)

- **prototype.id**: `mypage`
- **prototype label**: 월간 통계
- **app component**: `MyV1` (ROUTES `app`)
- **web component**: `WebV4` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/MyHubPage.vue` ✅ (허브 셸 · md 분기 단일 페이지)
- **route**: `/me` (`name: me`, `meta: { chrome, variant:'home', title:'마이', tab:'mypage' }`)
- **transitions**:
  - → [settings](#settings) — 셸 헤더(모바일) 우측 `⚙` Teleport → `/me/settings`
  - → [saved](#saved) — "저장" 탭/메뉴 → `/me/saved`
  - 내 사진 · 내 영상 · 스토리 탭 — **비활성(준비중)**, 라우트 미연결
  - (프로토타입 ROUTES `to`: `photos` · `saved` · `myVideos` · `storyLib` · `settings`)
- **behavior**: **허브 셸 + 진입 동선만** 구현. `md:hidden`(모바일: 프로필 헤더 + 가로 탭 스트립[통계 활성·내사진/내영상/스토리 비활성·저장 링크] + 월간 통계 "준비중" placeholder `Card`)와 `hidden md:block`(웹: 좌측 사이드바[프로필 `Card` + 세로 메뉴] + 본문 준비중 placeholder)를 한 페이지에서 모두 렌더. 데이터는 `useMeStore`의 `nickname`/`avatarUrl` ref만 읽음(`storeToRefs`) — 어느 레이아웃 subtree에서도 API 호출/타이머/구독 없음. `⚙` 버튼은 `useAppHeader().teleportTarget`(셸 헤더 우측 액션 슬롯)으로 Teleport — 딥링크 초기 마운트 시 슬롯 미부착 레이스를 피해 `onMounted`+`nextTick` 후 `v-if`로 fresh-mount(`FeedSearch`와 동일 패턴), 단독 마운트 시 타깃 null → `:disabled`로 무동작.
- **QA TODO**:
  - 프로필 헤더 ✅ — `nickname`(null 시 "냠냠 회원") + `UserAvatar`(avatar-url null 시 이니셜 폴백)
  - 진입 동선 ✅ — `⚙`→설정 · "저장"→`/me/saved`. 비활성 탭은 `aria-disabled`로 표기
  - `⚙` Teleport ✅ — 딥링크 초기 마운트 레이스 가드(`teleportReady`), 단독 마운트 무동작
  - 월간 통계 ⬜ — `GET /summaries/monthly`·`/stats/top-foods`·`/stats/meal-times`(BE 존재) FE 미배선("준비중" placeholder). 구현 시 월 캘린더·6개월 추이·자주 먹은 음식·식사 시간대로 교체(`TODO(#summaries)`)
  - **반영=실동작**(허브 셸) — `GET /me`(`ProfileController`) 수화 실재. **월간 통계 통계 API는 BE 존재하나 FE 미배선**(AI 코치는 MVP 제외).
- **구조 요약** (추출 `docs/prototype/structure/mypage.json` · 캡처 `captures/mypage-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "마이 `⚙`" → 프로필(냠냠러 · 🔥 32일 연속 기록 · 프로필 편집) → 가로 탭(통계/내 사진/저장/내 영상/스토리) → "← 2026년 5월 →" 월 네비 → **월간 통계** → ✨ AI 코치 인사이트(아침 거름·지방 24%·6개월 +9%p) → 합계 카드(평균 칼로리 1,420kcal·탄수 167g·단백질 58g·지방 38g) → 6개월 추이 차트 → 가장 많이 먹은 음식 Top5 → 영양소 비율(탄47/단29/지24) → 식사 시간대(아침08:20…) → TabBar.
  - **web 아웃라인**: 크롬(`🔒 …/me`) → 공통 헤더 → 좌측 프로필 사이드바(냠냠러 · 통계/내 사진 96/저장 46/내 영상 12/스토리 24/설정) → 본문 월간 통계(AI 코치 · 탄단지 비율 · 6개월 추이 · 감량 목표 · 추천 레시피 보기 · 합계 카드 · 차트 · Top5 · 식사 시간대).
  - **인터랙티브(tap · `cursor:pointer`)**: app 12 — `⚙` / 프로필 편집 / 통계·내 사진·저장·내 영상·스토리 / 추천 레시피 / TabBar 4. web 18 — 글로벌 nav · 검색 · 액션 / 프로필 메뉴(통계·사진·저장·영상·스토리·설정) / 월 네비 `←``→`.
- **구현 매핑**:
  - **가져갈 영역**: 프로필 헤더(`UserAvatar` + 닉네임) + 마이 서브 네비(통계/사진/저장/영상/스토리) + (후속) 월간 통계 대시보드(월 네비·합계·추이 차트·Top5·식사 시간대).
  - **frontend 경로**: 뷰 `features/me/pages/MyHubPage.vue` · 스토어 `features/me/store.ts`(`nickname`·`avatarUrl`) · 컴포넌트 `features/me/components/UserAvatar.vue` · `shared/design-system`(`Card`) · `shared/composables/useAppHeader`(`⚙` teleport).
  - **프로토타입 대비 델타**:
    - **월간 통계 전체 미배선** — 프로토타입의 AI 코치·6개월 추이·자주 먹은 음식·식사 시간대·영양소 비율은 "준비중" placeholder로 대체(`GET /summaries`·`/stats/*` BE 존재, FE 차트 미구현).
    - **연속 기록 배지(🔥 32일)·내 사진/영상/스토리 카운트** 미구현 — 서브 네비 탭만(카운트 없음), 사진/영상/스토리 탭 비활성.
    - 웹 전용 레이아웃은 구현됨(좌 사이드바 + 본문) — 단 본문 통계는 placeholder.

---

### settings — 설정

- **prototype.id**: `settings`
- **prototype label**: └ 설정
- **app component**: `SettingsV1` (ROUTES `app`)
- **web component**: `WebSettingsV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/SettingsHubPage.vue` ✅
- **route**: `/me/settings` (`name: me-settings`, `meta: { chrome, variant:'back', title:'설정' }`)
- **transitions**:
  - → [setAccount](#setaccount) — "프로필 편집" 행 → `/me/settings/account`
  - → [setGoal](#setgoal) — "목표 다시 설정" 행 → `/me/settings/goal`
  - → [setPassword](#setpassword) — "비밀번호 변경" 행 → `/me/settings/password`
  - → [auth](auth.md#auth) — "로그아웃" → `router.push({ name:'intro' })`(intro 진입 화면)
  - "연결계정" · "데이터 내보내기" 행 — **비활성**(라우트 미연결, 시각적 자리만)
  - (프로토타입 ROUTES `to`: `setAccount` · `setPassword` · `setLinked` · `setGoal` · `setExport` · `setTerms` · `setPrivacy` · `mypage`)
- **behavior**: 섹션형 리스트 `Card`(`divide-y`). 활성 행 3개(`RouterLink`: 프로필 편집·목표 다시 설정·비밀번호 변경) + 비활성 placeholder 2개(연결계정·데이터 내보내기, `aria-disabled`) + 로그아웃 `button`(마지막, 적색). **로그아웃** — `refresh`가 있으면 `POST /auth/logout`(`authService.postLogout`)로 refresh 토큰 best-effort 폐기 후, 실패·부재 무관하게 `auth.logout()` 로컬 정리 + `router.push({name:'intro'})`. 서버/스토어/라우터 예외도 흐름 밖으로 새지 않게 try 감싸고 관측 로그만 남김(자동 401 로그아웃은 토큰이 이미 무효라 서버 호출 안 함 — `http.ts logoutToIntro`와 동일 정책).
- **QA TODO**:
  - 활성 행 라우팅 ✅ — account/goal/password `RouterLink`(path-string)
  - 비활성 자리 ✅ — 연결계정·데이터 내보내기 `aria-disabled`(이번 범위 밖)
  - 로그아웃 ✅ — refresh 폐기 best-effort + 로컬 정리 보장 + intro 이동, 실패 시 관측 로그
  - **반영=실동작**(네비 허브) — `POST /auth/logout`(`AuthController`) 실재. 행 라우팅은 클라 네비.
- **구조 요약** (추출 `docs/prototype/structure/settings.json` · 캡처 `captures/settings-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 설정" → 계정 헤더(냠냠러 · 이메일 · 편집) → **계정**(👤 프로필 편집 › / 🔒 비밀번호 변경 › / 🔗 연결된 계정 카카오 › / 🎯 목표 다시 설정 -3kg ›) → **알림**(🔔 식사 시간 리마인더 / 📊 주간 리포트) → **데이터·개인정보**(🔐 공개 범위 친구만 › / ⬇ 내 데이터 내보내기 › / 🗑 기록 삭제 ›) → **앱 정보**(ℹ 버전 v1.0.2 › / 📄 이용약관 › / 🛡 개인정보 처리방침 ›) → 로그아웃 › / 회원 탈퇴 ›.
  - **web 아웃라인**: 크롬(`🔒 …/me/settings`) → 공통 헤더 → 브레드크럼(`마이 › 설정`) → 설정 섹션(계정 · 데이터·개인정보[공개 범위 전체/친구만/비공개 토글] · 알림 · 화면[다크 모드] · 앱 정보 · 계정 관리[로그아웃 / 회원 탈퇴]).
  - **인터랙티브(tap)**: app 12 — 뒤로 / 편집 / 프로필 편집 · 비밀번호 변경 · 연결된 계정 · 목표 다시 설정 / 내보내기 · 기록 삭제 / 이용약관 · 개인정보 처리방침 / 로그아웃 · 회원 탈퇴. web 32 — 글로벌 nav + 설정 행/토글 다수.
- **구현 매핑**:
  - **가져갈 영역**: 섹션형 설정 리스트(행 = 라벨 + `›` chevron) + 로그아웃 행.
  - **frontend 경로**: 뷰 `features/me/pages/SettingsHubPage.vue` · API `features/auth/api.ts`(`postLogout`) · 스토어 `features/auth/store.ts`(`refreshToken`·`logout`) · `shared/design-system`(`Card`).
  - **프로토타입 대비 델타**:
    - 구현은 **5행 + 로그아웃**만 — 프로토타입의 알림(리마인더·주간 리포트)·공개 범위·다크 모드·기록 삭제·앱 버전·회원 탈퇴는 **미구현**.
    - **연결계정·데이터 내보내기**는 비활성 placeholder(이번 범위 밖), **이용약관·개인정보 처리방침 행은 설정 허브에 미노출**(라우트도 없음).
    - 계정 헤더(이메일 표시·편집 버튼)·아이콘 글리프 미반영(텍스트 행만).

---

### setAccount — 설정 · 프로필 편집

- **prototype.id**: `setAccount`
- **prototype label**: └└ 설정 · 프로필 편집
- **app component**: `SettingsAccountV1` (ROUTES `app`)
- **web component**: `WebSettingsAccount` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/AccountSettingsPage.vue` ✅
- **route**: `/me/settings/account` (`name: me-settings-account`, `meta: { chrome, variant:'back', title:'프로필 편집' }`)
- **transitions**:
  - → [settings](#settings) — 저장 성공 시 `router.back()`(설정 허브 복귀)
  - (프로토타입 ROUTES `to`: `settings`)
- **behavior**: 닉네임(`PATCH /me`)·아바타(`POST /me/avatar`) 편집 — **두 변경은 독립**, 바뀐 것만 전송. `Input`(닉네임, 2~16자, `ProfileStepPage`와 동일 규칙) + 숨김 `<input type=file accept=image/jpeg,image/png>` + "사진 변경" `Button`(ghost) + `UserAvatar` 미리보기(선택 시 object URL, `onBeforeUnmount` revoke). 파일은 클라에서 JPEG/PNG·≤10MB 동기 검증(`CaptureStep1`과 동일 기준). `canSubmit` = 닉네임 유효 ∧ (닉네임 변경 ∨ 사진 선택) ∧ ¬submitting. 제출 시 `meStore.updateProfile({nickname})`(변경 시) + `meStore.uploadAvatar(file)`(선택 시) → `router.back()`. 실패 시 `response.data.detail` 또는 "저장에 실패했습니다. 다시 시도해주세요." 인라인. **이메일 필드는 표시하지 않음** — `GET /me` 응답에 email이 없어 프론트에 영속되지 않으므로(위조 회피).
- **QA TODO**:
  - 닉네임 검증 ✅ — 2~16자(`nicknameError`), 미충족 시 저장 비활성
  - 아바타 ✅ — JPEG/PNG·≤10MB 클라 검증, object URL 미리보기 + revoke, `POST /me/avatar` 단독 영속(후속 PATCH 없음)
  - 부분 저장 ✅ — 바뀐 필드만 전송(닉네임/아바타 독립), 둘 다 무변경 시 저장 비활성
  - 로딩/에러 ✅ — `submitting` 가드 + `Button` loading, `detail` 폴백 에러
  - **반영=실동작** — `PATCH /me`·`POST /me/avatar`(`ProfileController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/setAccount.json` · 캡처 `captures/setAccount-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 프로필 편집" → 안내("계정에 등록된 기본 정보예요…") → 아바타 + "사진 변경"(JPG·PNG·최대 5MB) → 닉네임(냠냠러) / 아이디(@…) / 이메일(…·로그인에 사용) / 휴대폰 / 생년월일 / 성별(여성·남성·비공개) → 취소 · 저장.
  - **web 아웃라인**: 크롬(`🔒 …/me/settings`) → 공통 헤더 → 브레드크럼(`마이 › 설정 › 프로필 편집`) → 동일 폼(저장/취소 순서만 web에서 상하 반대).
  - **인터랙티브(tap)**: app 4 — 뒤로 / 사진 변경 / 취소 / 저장. web 24 — 글로벌 nav + 사진 변경 / 성별 토글 / 저장·취소. (와이어프레임이라 입력 필드는 표시용 `div`.)
- **구현 매핑**:
  - **가져갈 영역**: 아바타 미리보기 + "사진 변경" + 닉네임 `Input` + 저장 `Button`.
  - **frontend 경로**: 뷰 `features/me/pages/AccountSettingsPage.vue` · API `features/me/api.ts`(`patchMe`·`postAvatar`) · 스토어 `features/me/store.ts`(`updateProfile`·`uploadAvatar`·`nickname`·`avatarUrl`) · 컴포넌트 `features/me/components/UserAvatar.vue` · `shared/design-system`(`Input`·`Button`).
  - **프로토타입 대비 델타**:
    - **닉네임 + 아바타만 편집** — 프로토타입의 아이디·이메일(읽기)·휴대폰·생년월일·성별 필드는 미구현(이메일은 미영속이라 의도적 제외).
    - 사진 제한 표기 차이(프로토타입 "최대 5MB" ↔ 구현 ≤10MB).
    - 웹 split 미구현(단일 반응형 컬럼) + 브레드크럼 미구현(공통 델타).

---

### setPassword — 설정 · 비밀번호 변경

- **prototype.id**: `setPassword`
- **prototype label**: └└ 설정 · 비밀번호 변경
- **app component**: `SettingsPasswordV1` (ROUTES `app`)
- **web component**: `WebSettingsPassword` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/PasswordSettingsPage.vue` ✅
- **route**: `/me/settings/password` (`name: me-settings-password`, `meta: { chrome, variant:'back', title:'비밀번호 변경' }`)
- **transitions**:
  - → [settings](#settings) — 변경 성공 시 `router.back()`(설정 허브 복귀)
  - (프로토타입 ROUTES `to`: `settings`)
- **behavior**: 현재 비밀번호 / 새 비밀번호(8자+) / 새 비밀번호 확인 `Input`(전부 `type=password`). 검증은 가입(`EmailSignupPage`)과 동일 복제(공용 추출 없음 — 단일 사용처). `canSubmit` = 현재>0 ∧ 새≥8 ∧ 새=확인 ∧ ¬submitting. 제출 시 `authService.postChangePassword({current_password, new_password})` → `POST /auth/password/change` → `router.back()`. **현재 비번 불일치는 `422 code=INVALID_PASSWORD`로 분기**해 현재 비번 필드 인라인 에러("현재 비밀번호가 일치하지 않습니다.") — **401을 쓰지 않음**(전역 인터셉터가 401을 세션 만료로 보고 refresh→logout을 트리거하므로 단순 오타가 강제 로그아웃을 유발). 그 외 실패 → "비밀번호 변경에 실패했습니다. 잠시 후 다시 시도해주세요." 폼 에러.
- **QA TODO**:
  - 검증 ✅ — 새 비번 8자+(`newPasswordError`) · 확인 일치(`newPasswordConfirmError`), 미충족 시 제출 비활성
  - 현재 비번 오류 ✅ — `422 INVALID_PASSWORD`(`isApiError(e) && e.code`)를 현재 비번 필드 인라인으로(401 미사용)
  - 로딩 ✅ — `submitting` 가드 + `Button` loading
  - **반영=모킹** — FE 페이지 구현 완료이나 **BE `/auth/password/change` 미구현**(`AuthController`·`ProfileController`에 매핑 없음 — `frontend/src/mocks/handlers.ts`의 MSW 핸들러만 존재, `422 INVALID_PASSWORD` 분기도 mock에서 재현). 실 BE 연결 시 코드 변경 없이 동작.
- **구조 요약** (추출 `docs/prototype/structure/setPassword.json` · 캡처 `captures/setPassword-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 비밀번호 변경" → 안내("안전을 위해 주기적으로 변경…") → 현재 비밀번호 / 새 비밀번호(•••• · "8자 이상 · 영문/숫자/특수문자 조합" · "강도: 보통") / 새 비밀번호 확인 → 취소 · 변경하기.
  - **web 아웃라인**: 크롬(`🔒 …/me/settings`) → 공통 헤더 → 브레드크럼(`마이 › 설정 › 비밀번호 변경`) → 동일 폼(변경하기/취소 순서만 web에서 반대).
  - **인터랙티브(tap)**: app 3 — 뒤로 / 취소 / 변경하기. web 20 — 글로벌 nav + 변경하기 · 취소.
- **구현 매핑**:
  - **가져갈 영역**: 현재/새/확인 비밀번호 `Input` 3개 + "비밀번호 변경" `Button`.
  - **frontend 경로**: 뷰 `features/me/pages/PasswordSettingsPage.vue` · API `features/auth/api.ts`(`postChangePassword`) · 에러 판별 `shared/services/http`(`isApiError`) · `shared/design-system`(`Input`·`Button`) · mock `frontend/src/mocks/handlers.ts`.
  - **프로토타입 대비 델타**:
    - **비밀번호 강도 미터 미구현** — 프로토타입 "강도: 보통" 표시 대신 helper "영문·숫자 조합 권장"만.
    - **BE 부재 → MSW 모킹**(BE wiring 범위 외).
    - 웹 split 미구현(단일 반응형 컬럼) + 브레드크럼 미구현(공통 델타).

---

### setLinked — 설정 · 연결된 계정

- **prototype.id**: `setLinked`
- **prototype label**: └└ 설정 · 연결된 계정
- **app component**: `SettingsLinkedV1` (ROUTES `app`)
- **web component**: `WebSettingsLinked` (ROUTES `web`)
- **vue file**: _미구현(planned)_ — 라우트/컴포넌트 없음
- **route**: _미구현_ — 설정 허브([settings](#settings))에 "연결계정" **비활성 placeholder 행**만(라우트 미연결)
- **transitions**:
  - → [settings](#settings) — (계획) 뒤로 → 설정 허브
  - (프로토타입 ROUTES `to`: `settings`)
- **behavior**: **미구현.** 프로토타입 — 소셜 IDP 연결 관리: 카카오(연결됨 · 해제), 구글·애플(연결). "마지막 로그인 수단은 해제할 수 없어요 — 먼저 비밀번호를 설정해주세요" 가드 문구. 현 상태 — **BE 엔드포인트 부재**: `AuthIdentity` 도메인(USER 1:N, kakao/email provider 저장)은 내부에 존재하나 목록/연결/해제 REST(`/me/identities` 등)는 미노출(§5 BE wiring 범위 외) + FE 라우트/컴포넌트 미구현. 설정 허브에는 비활성 자리만.
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=모킹/미구현** — FE☐(설정 허브 비활성 placeholder) · BE☐(`AuthIdentity` 도메인은 있으나 연결/해제 엔드포인트 부재). "마지막 수단 해제 차단" 정책은 구현 시 서버 검증 필요.
- **구조 요약** (추출 `docs/prototype/structure/setLinked.json` · 캡처 `captures/setLinked-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 연결된 계정" → 안내("소셜 계정을 연결하면 더 빠르게 로그인…") → K 카카오(nyamnyam@kakao.com · 연결됨 · 해제) → G 구글(연결) → 애플(연결) → 가드 문구("마지막 로그인 수단은 해제할 수 없어요. 먼저 비밀번호를 설정해주세요.").
  - **web 아웃라인**: 크롬(`🔒 …/me/settings`) → 공통 헤더 → 브레드크럼(`마이 › 설정 › 연결된 계정`) → 동일 구성.
  - **인터랙티브(tap)**: app 4 — 뒤로 / 해제(카카오) / 연결(구글) / 연결(애플). web 21 — 글로벌 nav + 해제·연결.
- **구현 매핑**:
  - **가져갈 영역**: (계획) IDP 행(아이콘 + provider + 상태) + 연결/해제 토글 + 마지막 수단 가드 안내.
  - **frontend 경로**: 빌드 시 신설(예: `features/me/pages/LinkedAccountsPage.vue`) · 카카오 연동은 `features/auth/kakao.ts` 재사용 · BE는 `AuthIdentity` 기반 신규 엔드포인트 필요.
  - **프로토타입 대비 델타**:
    - **전체 미구현** — 라우트·컴포넌트·연결/해제 엔드포인트 부재.
    - 설정 허브 "연결계정" 행은 비활성 placeholder(시각적 자리만).

---

### setGoal — 설정 · 목표 다시 설정

- **prototype.id**: `setGoal`
- **prototype label**: └└ 설정 · 목표 다시 설정
- **app component**: `SettingsGoalV1` (ROUTES `app`)
- **web component**: `WebSettingsGoal` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/GoalSettingsPage.vue` ✅
- **route**: `/me/settings/goal` (`name: me-settings-goal`, `meta: { chrome, variant:'back', title:'목표 다시 설정' }`)
- **transitions**:
  - → [settings](#settings) — 저장 성공 시 `router.back()`(설정 허브 복귀)
  - (프로토타입 ROUTES `to`: `settings`)
- **behavior**: 목표 칼로리 `Input`(number) + 탄/단/지 비율 `Input` 3개(합 100% 검증). 폼/검증은 온보딩 `GoalStepPage`와 동일 복제(공용 추출 없음 — 온보딩 무회귀 우선, ~50줄 중복 허용). **마운트 시 prefill** — 신체정보(`heightCm`·`weightKg`·`targetWeightKg`)가 모두 있으면 `meService.postGoalPreview`(`POST /me/goal/preview`)로 AI 추천을 다시 계산해 채우고, 비어있거나 preview 실패 시 store의 현재 목표값(없으면 기본값 50/25/25)으로 조용히 폴백(하드 에러 없음). `macroError` = 각 비율 1~100 ∧ 합 100. `canSubmit` = 목표 칼로리>0 ∧ ¬macroError ∧ ¬submitting. 제출 시 `meStore.updateGoal(...)` → `PUT /me/goal`(store의 Me 갱신 → 홈/통계 반영) → `router.back()`. 온보딩과 달리 `completeOnboarding`/`/home` 이동은 쓰지 않음.
- **QA TODO**:
  - prefill ✅ — 신체정보 완비 시 `POST /me/goal/preview` 재계산, 부재/실패 시 저장 목표값 폴백(조용히)
  - 비율 검증 ✅ — 각 1~100 ∧ 합 100(`macroError`), 미충족 시 저장 비활성
  - 저장 반영 ✅ — `PUT /me/goal`로 store Me 갱신 → 홈/통계 즉시 반영, 성공 시 `router.back()`
  - 로딩/에러 ✅ — `submitting` 가드 + `Button` loading, `detail` 폴백 에러
  - **반영=실동작** — `POST /me/goal/preview`·`PUT /me/goal`(`ProfileController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/setGoal.json` · 캡처 `captures/setGoal-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 목표 다시 설정" → 안내("목표 칼로리·탄단지를 자동으로 다시 계산…") → 신체정보·목표 카드(키 172 / 현재 68 / 목표 62) → 일일 목표 칼로리(1,720 · "✎ 탭하여 수정") → 탄단지·그램/비율("추천값으로 리셋" · 탄 215g 50% / 단 129g 30% / 지 38g 20%) → "✨ 그램 ↔ 비율 자동 연동" → 취소 · 목표 저장.
  - **web 아웃라인**: 크롬(`🔒 …/me/settings`) → 공통 헤더 → 브레드크럼(`마이 › 설정 › 목표 다시 설정`) → 동일 구성("합계는 항상 100%로 유지").
  - **인터랙티브(tap)**: app 3 — 뒤로 / 취소 / 목표 저장. web 21 — 글로벌 nav + 추천값으로 리셋 / 목표 저장 · 취소.
- **구현 매핑**:
  - **가져갈 영역**: 목표 칼로리 `Input` + 탄/단/지 비율 `Input`(합 100 검증) + 저장 `Button`.
  - **frontend 경로**: 뷰 `features/me/pages/GoalSettingsPage.vue` · API `features/me/api.ts`(`postGoalPreview`·`putGoal`) · 스토어 `features/me/store.ts`(`updateGoal`·신체/목표 ref) · `shared/design-system`(`Input`·`Button`). 온보딩 원본 `features/onboarding/.../GoalStepPage.vue`.
  - **프로토타입 대비 델타**:
    - **신체정보 인라인 편집·슬라이더·그램↔비율 자동 연동 미구현** — 구현은 number `Input` 폼(비율 %만, 그램 표기 없음). 신체정보 수정은 별도(온보딩 body STEP).
    - **"추천값으로 리셋" 버튼 없음** — 마운트 시 preview 자동 prefill로 대체.
    - 웹 split 미구현(단일 반응형 컬럼) + 브레드크럼 미구현(공통 델타).

---

### setExport — 설정 · 데이터 내보내기

- **prototype.id**: `setExport`
- **prototype label**: └└ 설정 · 데이터 내보내기
- **app component**: `SettingsExportV1` (ROUTES `app`)
- **web component**: `WebSettingsExport` (ROUTES `web`)
- **vue file**: _미구현(planned)_ — 라우트/컴포넌트 없음
- **route**: _미구현_ — 설정 허브([settings](#settings))에 "데이터 내보내기" **비활성 placeholder 행**만(라우트 미연결)
- **transitions**:
  - → [settings](#settings) — (계획) 뒤로 → 설정 허브
  - (프로토타입 ROUTES `to`: `settings`)
- **behavior**: **미구현.** 프로토타입 — 내보낼 데이터 선택(식사 기록·사진·내 영상/레시피·통계/리포트 체크) + 파일 형식(CSV 엑셀 / JSON 백업용 / ZIP 사진 포함) + "데이터 준비에는 최대 24시간… 완료되면 이메일로 다운로드 링크" 안내 → 내보내기 요청. 현 상태 — **BE 비동기 작업 엔드포인트(`/export` 등) 부재**(§5 BE wiring 범위 외) + FE 라우트/컴포넌트 미구현. 설정 허브에는 비활성 자리만.
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=모킹/미구현** — FE☐(설정 허브 비활성 placeholder) · BE☐(내보내기 작업/다운로드 엔드포인트 부재). 비동기 작업 + 이메일 알림 인프라 필요.
- **구조 요약** (추출 `docs/prototype/structure/setExport.json` · 캡처 `captures/setExport-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 내 데이터 내보내기" → 안내("기록한 데이터를 파일로… 준비되면 이메일로 링크") → 내보낼 데이터(✓ 식사 기록 1,284개 / ✓ 사진 96장·약 240MB / 내 영상·레시피 12편 / ✓ 통계·리포트 14건) → 파일 형식(CSV 엑셀 / JSON 백업용 / ZIP 사진 포함) → ℹ 24시간 안내 → 내보내기 요청.
  - **web 아웃라인**: 크롬(`🔒 …/me/settings`) → 공통 헤더 → 브레드크럼(`마이 › 설정 › 내 데이터 내보내기`) → 동일 구성(형식 설명 더 상세).
  - **인터랙티브(tap)**: app 2 — 뒤로 / 내보내기 요청. web 26 — 글로벌 nav + 데이터 체크 4 / 형식 3 / 내보내기 요청.
- **구현 매핑**:
  - **가져갈 영역**: (계획) 데이터 범위 체크리스트 + 파일 형식 선택 + 내보내기 요청 + 비동기 안내.
  - **frontend 경로**: 빌드 시 신설(예: `features/me/pages/DataExportPage.vue`) · BE 비동기 export 작업 + 다운로드 링크 발송 신규 필요.
  - **프로토타입 대비 델타**:
    - **전체 미구현** — 라우트·컴포넌트·export 작업 엔드포인트 부재.
    - 설정 허브 "데이터 내보내기" 행은 비활성 placeholder.

---

### setTerms — 설정 · 이용약관

- **prototype.id**: `setTerms`
- **prototype label**: └└ 설정 · 이용약관
- **app component**: `SettingsTermsV1` (ROUTES `app`)
- **web component**: `WebSettingsTerms` (ROUTES `web`)
- **vue file**: _미구현(planned)_ — 라우트/컴포넌트 없음
- **route**: _미구현_ — 설정 허브([settings](#settings))에 **미노출**(행·라우트 모두 없음)
- **transitions**:
  - → [settings](#settings) — (계획) 뒤로 → 설정 허브
  - (프로토타입 ROUTES `to`: `settings`)
- **behavior**: **미구현.** 프로토타입 — 정적 이용약관 문서(시행일 + 제1~6조: 목적·정의·약관 효력 및 변경·서비스 제공·회원 의무·책임의 한계, 문의 privacy@nyamnyam.app), 스크롤 본문. 현 상태 — 문서 서빙 엔드포인트(`/terms` 등)·FE 라우트/컴포넌트 모두 부재(설정 허브 미노출). 정적 콘텐츠라 BE 의존 없이 정적 자산/번들로도 구현 가능(후속).
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=모킹/미구현** — FE☐(설정 허브 미노출) · BE 의존 없음(`—`, 정적 문서). 구현 시 정적 번들/마크다운으로 처리 가능.
- **구조 요약** (추출 `docs/prototype/structure/setTerms.json` · 캡처 `captures/setTerms-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 이용약관" → "최종 업데이트·시행일: 2026년 3월 1일" → 본문(제1조 목적 / 제2조 정의 / 제3조 약관의 효력 및 변경 / 제4조 서비스의 제공 / 제5조 회원의 의무 / 제6조 책임의 한계) → 문의 privacy@nyamnyam.app.
  - **web 아웃라인**: 크롬(`🔒 …/me/settings`) → 공통 헤더 → 브레드크럼(`마이 › 설정 › 이용약관`) → 동일 본문(web은 제6조 콘텐츠 저작권 + 제7조 책임의 한계로 1개 더 분화).
  - **인터랙티브(tap)**: app 1 — 뒤로. web 18 — 글로벌 nav + 뒤로.
- **구현 매핑**:
  - **가져갈 영역**: (계획) 정적 약관 본문 + 시행일 헤더 + 스크롤.
  - **frontend 경로**: 빌드 시 신설(예: `features/me/pages/TermsPage.vue` 또는 정적 마크다운). BE 불요.
  - **프로토타입 대비 델타**:
    - **전체 미구현** — 라우트·컴포넌트 부재, 설정 허브 미노출.
    - 조항 수 차이(app 6조 ↔ web 7조) — 구현 시 최종 약관 텍스트 확정 필요.

---

### setPrivacy — 설정 · 개인정보 처리방침

- **prototype.id**: `setPrivacy`
- **prototype label**: └└ 설정 · 개인정보 처리방침
- **app component**: `SettingsPrivacyV1` (ROUTES `app`)
- **web component**: `WebSettingsPrivacy` (ROUTES `web`)
- **vue file**: _미구현(planned)_ — 라우트/컴포넌트 없음
- **route**: _미구현_ — 설정 허브([settings](#settings))에 **미노출**(행·라우트 모두 없음)
- **transitions**:
  - → [settings](#settings) — (계획) 뒤로 → 설정 허브
  - (프로토타입 ROUTES `to`: `settings`)
- **behavior**: **미구현.** 프로토타입 — 정적 개인정보 처리방침 문서(시행일 + 1~6항: 수집 항목·이용 목적·보유 기간·제3자 제공·이용자의 권리·안전성 확보 조치, 문의 privacy@nyamnyam.app), 스크롤 본문. 현 상태 — 문서 서빙 엔드포인트(`/privacy` 등)·FE 라우트/컴포넌트 모두 부재(설정 허브 미노출). 정적 콘텐츠라 BE 의존 없이 구현 가능(후속). 본문 中 "설정 > 내 데이터 내보내기"를 통한 데이터 사본 권리를 명시 — [setExport](#setexport)와 연동 예정.
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=모킹/미구현** — FE☐(설정 허브 미노출) · BE 의존 없음(`—`, 정적 문서). 구현 시 정적 번들/마크다운으로 처리 가능.
- **구조 요약** (추출 `docs/prototype/structure/setPrivacy.json` · 캡처 `captures/setPrivacy-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 개인정보 처리방침" → "최종 업데이트·시행일: 2026년 3월 1일" → 본문(1. 수집 항목[필수 이메일·비밀번호·닉네임 / 선택 사진·신체정보·기록 / 자동수집 로그] / 2. 이용 목적 / 3. 보유 및 이용 기간 / 4. 제3자 제공 / 5. 이용자의 권리 / 6. 안전성 확보 조치) → 문의 privacy@nyamnyam.app.
  - **web 아웃라인**: 크롬(`🔒 …/me/settings`) → 공통 헤더 → 브레드크럼(`마이 › 설정 › 개인정보 처리방침`) → 동일 본문.
  - **인터랙티브(tap)**: app 1 — 뒤로. web 18 — 글로벌 nav + 뒤로.
- **구현 매핑**:
  - **가져갈 영역**: (계획) 정적 처리방침 본문 + 시행일 헤더 + 스크롤.
  - **frontend 경로**: 빌드 시 신설(예: `features/me/pages/PrivacyPage.vue` 또는 정적 마크다운). BE 불요.
  - **프로토타입 대비 델타**:
    - **전체 미구현** — 라우트·컴포넌트 부재, 설정 허브 미노출.
    - 본문의 "내 데이터 내보내기" 권리는 [setExport](#setexport) 구현과 함께 정합 확인 필요.
