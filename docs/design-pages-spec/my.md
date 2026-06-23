# 페이지 명세 — 마이

기반 프로토타입: `docs/prototype/f5-standalone.html` (런타임 SPA)

> **작성 상태.** 마이 그룹 **24화면 전체 작성 완료**(Step 4 그룹 루프 5/6). **마이① settings 9화면**(`mypage` … `setPrivacy`) + **마이② 영상·스토리 15화면**(`photos` · `saved` · `myVideos` · `myVideoDetail` · `myVideoDetailChapter` · `myVideoDetailNutrition` · `importVideo` · `importVideo2` · `importVideo3` · `importEditNutrition` · `importEditIng` · `importEditStep` · `storyLib` · `storyLibActions` · `shareSheet`). 각 블록 = 9불릿 스키마 + 구조 요약 · 구현 매핑 2항목. 반영 모드(실동작/모킹/미구현)는 §2 FE/BE 컬럼 + 실 BE 컨트롤러 확인 기준. **develop 기준 stale 정정**: 마이②의 10개 미구현(planned) 화면 중 importVideo·importVideo2·importVideo3·importEditNutrition·importEditIng·importEditStep·storyLib·storyLibActions·shareSheet 9개 + 마이① setLinked·setExport·setTerms·setPrivacy·photos 5개 = **14화면이 origin/develop에 구현 완료됨** — 각 화면 vue file·route·반영= 실측값으로 정정. 진행 추적은 `_structure-rebuild-plan.md` §6.2.
>
> **권위 재정렬(2026-06-23).** 본 명세의 **설계 권위 = F5 캡처(`captures/<id>-{app,web}.png`) + 구조(`structure/<id>.json`)**다. 각 화면의 **프로토타입 대비 델타는 "현 구현이 정답"이 아니라 캡처에 맞춰야 할 정합 대상(구현 갭)**으로 읽으며 `[LAYOUT]`/`[VISUAL]`/`[FUNCTIONAL]`/`[COSMETIC]`/`[PLANNED]` 태그로 분류한다. **단 `[IMPROVE]` 항목은 보안·시맨틱 의도적 개선이라 보존(역행 금지)** — `## 보존 목록` 참조. **인벤토리 권위**(어떤 화면이 존재하나 = `window.ROUTES`)와 **반영 모드**(`실동작|모킹|미구현`, 현 코드 상태의 사실 진술)는 본 재정렬과 무관. 정합 구현은 이슈 #41~#45 추적, **이번 변경은 문서만(코드 0)**.

## 프로토타입 진입 방법

1. `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).
4. 기계 추출 근거 — 구조: `node docs/prototype/extract-structure.mjs <id>` → `docs/prototype/structure/<id>.json`(아웃라인·인터랙티브·a11y) · 캡처: `node docs/prototype/capture-screens.mjs <id>` → `docs/design-pages-spec/captures/<id>-{app,web}.png`. 레지스트리 권위는 `structure/_routes.json`(`{ id, group, label, app, web, to }`).

## 카테고리 공통 규약

- **앱 셸**: 영속 헤더 + 하단 TabBar(`frontend/src/layouts/AppLayout.vue`). `/me`(마이 허브)·`/me/recipes`(내 영상, #28)는 **탭 화면**(`meta.chrome` + `variant:'home'` + `tab:'mypage'`, title "마이"). 설정 서브 페이지(`/me/settings`·`/account`·`/goal`·`/password`)는 **back 크롬**(`variant:'back'`, 탭바 없음, back=`router.back()`).
- **마이 store 수화(공통)**: 진입 전 전역 가드가 `GET /me`로 `useMeStore`를 수화하므로(`features/me/store.ts`), 마이 화면들은 추가 fetch 없이 store ref(`nickname`·`avatarUrl`·`heightCm`·`targetKcal` 등)만 읽는다.
- **웹 split/전용 레이아웃(공통 델타)**: 프로토타입 web은 좌측 글로벌 nav(로고·홈/레시피/추천·검색·끼니/영상/스토리 액션) + 우측 패널 + 브레드크럼(`마이 › 설정 › …`) 구성. 현 구현의 글로벌 web 바는 `AppLayout`이 제공하고, 브레드크럼은 `MyBreadcrumb.vue` 공유 컴포넌트로 #44에서 구현 완료 — 설정 8화면·갤러리·허브 전체 적용, `›` 구분자·RouterLink 클릭화. `mypage`만 페이지 자체에 `md:` 분기 전용 web 레이아웃(좌 사이드바 + 본문)을 둔다 — 설정 서브 4페이지는 **단일 반응형 컬럼**(`max-w-screen-sm`/`md:max-w-screen-xl` 폭만 조절, 앱/웹 공용). 화면별 델타에서 재언급.
- **저장 레시피**: `saved_recipes` 테이블, 토글 방식(`saved` 화면 — 마이②).
- **영상 가져오기 ASYNC 패턴**: `POST /my-recipes/import`(body `{ source:"youtube|instagram", source_url }`) → `{ recipe_id, status:"processing" }` 즉시 반환 후 `GET /my-recipes/{recipeId}/status` 폴링(1.5~2초 · `{ status, stage? }`). `stage`(download/transcript/ai/nutrition/publish)는 **DB 미저장 휘발성 진행률**(워커 캐시 기록)이라 진행 표시 전용, `status`(processing/review/live/failed)만 영속(`importVideo*` — 마이②). ⚠️ 구 develop의 `POST /videos/import`·`{ id, status }`는 stale — `docs/API.md §8` 기준 정정. **단 import·status·내 영상 목록(`GET /me/recipes`)·`publish` BE 엔드포인트는 모두 미구현**(§5 BE wiring 범위 외).
- **반영 모드 기준**: §2 FE/BE 컬럼 + 실 BE 컨트롤러(`ProfileController`·`StatisticsController`/`StatisticsStatsController`·`AuthController`) 확인. 둘 다 동작이면 실동작, 그 외 모킹/미구현. **설정 그룹 실 BE 표면**: `ProfileController`에 `GET /me`·`PATCH /me`·`PATCH /me/body`·`POST /me/goal/preview`·`PUT /me/goal`·`POST /me/avatar`·`DELETE /me` 존재. **비밀번호 변경·연결계정·데이터 내보내기·약관/개인정보 문서 엔드포인트는 부재**(§5 BE wiring 범위 외). **마이② 실 BE 표면**(`recipe`·`story` 컨트롤러): 저장 목록 `GET /me/saved`(`SavedRecipeListController`)·레시피 상세 `GET /recipes/{id}`·`/chapters`·메타/영양/재료/단계 편집 `PATCH /recipes/{id}`·`PATCH /recipes/{id}/nutrition`·`PUT /recipes/{id}/ingredients`·`PUT /recipes/{id}/steps`·삭제 `DELETE /recipes/{id}`(`RecipeController`)·스토리 목록 `GET /me/stories`(`MyStoryController`)·스토리 삭제 `DELETE /stories/{id}`(`StoryController`) 존재. **영상 import/status·`GET /me/recipes`·`publish`·사진 목록 전용 엔드포인트는 부재**, 공유(shareSheet)는 네이티브/Web Share API라 BE 불요.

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
- **behavior**: 모바일/웹 모두 **월간 통계 대시보드 구현 완료**. `MyProfileTabs`/`MyHubSidebar` 허브 셸 위에 `GET /summaries/monthly`·`GET /stats/top-foods`·`GET /stats/meal-times`를 월 상태 기준으로 동시 호출하고, 좌우 화살표로 월 이동 시 3 API를 재호출한다. 본문은 평균 카드, 6개월 추이 **꺾은선 그래프**, Top5, 영양소 비율, 식사 시간대를 렌더하며 `recorded_days=0`·`items=[]`·`average_time=null`도 그레이스풀 처리. `⚙` 버튼은 `useAppHeader().teleportTarget`(셸 헤더 우측 액션 슬롯)으로 Teleport — 딥링크 초기 마운트 시 슬롯 미부착 레이스를 피해 `onMounted`+`nextTick` 후 `v-if`로 fresh-mount(`FeedSearch`와 동일 패턴), 단독 마운트 시 타깃 null → `:disabled`로 무동작.
- **QA TODO**:
  - 프로필 헤더 ✅ — `nickname`(null 시 "냠냠 회원") + `UserAvatar`(avatar-url null 시 이니셜 폴백)
  - 진입 동선 ✅ — `⚙`→설정 · "저장"→`/me/saved`. 비활성 탭은 `aria-disabled`로 표기
  - `⚙` Teleport ✅ — 딥링크 초기 마운트 레이스 가드(`teleportReady`), 단독 마운트 무동작
  - 월간 통계 ✅ — `GET /summaries/monthly`·`/stats/top-foods`·`/stats/meal-times` FE 배선 완료. 월 이동, 빈 상태, 6개월 추이, Top5, 식사 시간대 렌더 동작 확인.
  - **반영=실동작** — `GET /me`(`ProfileController`) 수화 + 월간 통계 3 API FE 배선 완료. 단 **월간 AI 코치 인사이트 API는 BE 부재**라 placeholder 안내로 유지.
- **구조 요약** (추출 `docs/prototype/structure/mypage.json` · 캡처 `captures/mypage-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "마이 `⚙`" → 프로필(냠냠러 · 🔥 32일 연속 기록 · 프로필 편집) → 가로 탭(통계/내 사진/저장/내 영상/스토리) → "← 2026년 5월 →" 월 네비 → **월간 통계** → ✨ AI 코치 인사이트(아침 거름·지방 24%·6개월 +9%p) → 합계 카드(평균 칼로리 1,420kcal·탄수 167g·단백질 58g·지방 38g) → 6개월 추이 차트 → 가장 많이 먹은 음식 Top5 → 영양소 비율(탄47/단29/지24) → 식사 시간대(아침08:20…) → TabBar.
  - **web 아웃라인**: 크롬(`🔒 …/me`) → 공통 헤더 → 좌측 프로필 사이드바(냠냠러 · 통계/내 사진 96/저장 46/내 영상 12/스토리 24/설정) → 본문 월간 통계(AI 코치 · 탄단지 비율 · 6개월 추이 · 감량 목표 · 추천 레시피 보기 · 합계 카드 · 차트 · Top5 · 식사 시간대).
  - **인터랙티브(tap · `cursor:pointer`)**: app 12 — `⚙` / 프로필 편집 / 통계·내 사진·저장·내 영상·스토리 / 추천 레시피 / TabBar 4. web 18 — 글로벌 nav · 검색 · 액션 / 프로필 메뉴(통계·사진·저장·영상·스토리·설정) / 월 네비 `←``→`.
- **구현 매핑**:
  - **가져갈 영역**: 프로필 헤더(`UserAvatar` + 닉네임) + 마이 서브 네비(통계/사진/저장/영상/스토리) + (후속) 월간 통계 대시보드(월 네비·합계·추이 차트·Top5·식사 시간대).
  - **frontend 경로**: 뷰 `features/me/pages/MyHubPage.vue` · 스토어 `features/me/store.ts`(`nickname`·`avatarUrl`) · 컴포넌트 `features/me/components/UserAvatar.vue` · `shared/design-system`(`Card`) · `shared/composables/useAppHeader`(`⚙` teleport).
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **월간 AI 코치 인사이트만 미연동** — 통계 본체(평균 카드·6개월 추이·Top5·영양소 비율·식사 시간대)는 구현 완료. 다만 백엔드에 월간 AI 인사이트 계약이 없어 안내 placeholder로 유지.
    - [FUNCTIONAL] **연속 기록 배지(🔥 32일)** — 사이드바/프로필탭 이모지·순서 정합 완료(#44). **내 사진/영상/스토리 카운트** 미구현(BE-blocked: 실 카운트/streak 집계 엔드포인트 미보유, 더미 상수 유지).
    - [LAYOUT] 웹 전용 레이아웃은 구현됨(좌 사이드바 + 본문) — 단 본문 통계는 placeholder.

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
    - [FUNCTIONAL] **앱 버전**(`package.json` 동적 바인딩)·**회원 탈퇴**(BottomSheet 확인 다이얼로그 + `DELETE /me` FE 배선) #44에서 구현 완료. 미구현(BE-blocked): 알림(리마인더·주간 리포트)·공개 범위·다크 모드·기록 삭제.
    - [FUNCTIONAL] **연결계정·데이터 내보내기**는 비활성 placeholder(이번 범위 밖), **이용약관·개인정보 처리방침 행은 설정 허브에 미노출**(라우트도 없음).
    - [VISUAL] 계정 헤더(이메일 표시·편집 버튼)·아이콘 글리프 미반영(텍스트 행만).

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
    - [IMPROVE] **닉네임 + 아바타만 편집** — 프로토타입의 아이디·이메일(읽기)·휴대폰·생년월일·성별 필드는 미구현(이메일은 미영속이라 의도적 제외).
    - [COSMETIC] 사진 제한 표기 차이(프로토타입 "최대 5MB" ↔ 구현 ≤10MB).
    - [LAYOUT] 웹 split 미구현(단일 반응형 컬럼). 브레드크럼 `마이 › 설정 › 프로필 편집` 구현 완료(#44 공통 델타).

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
    - [FUNCTIONAL] **비밀번호 강도 미터** #44에서 DS `PasswordStrength.vue` 재사용으로 구현 완료.
    - [FUNCTIONAL] **BE 부재 → MSW 모킹**(BE wiring 범위 외).
    - [LAYOUT] 웹 split 미구현(단일 반응형 컬럼). 브레드크럼 `마이 › 설정 › 비밀번호 변경` 구현 완료(#44 공통 델타).

---

### setLinked — 설정 · 연결된 계정

- **prototype.id**: `setLinked`
- **prototype label**: └└ 설정 · 연결된 계정
- **app component**: `SettingsLinkedV1` (ROUTES `app`)
- **web component**: `WebSettingsLinked` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/LinkedAccountsPage.vue` ✅
- **route**: `/me/settings/linked` (`name: me-settings-linked`) — 설정 허브([settings](#settings)) "연결계정" 행 라우트 연결됨
- **transitions**:
  - → [settings](#settings) — (계획) 뒤로 → 설정 허브
  - (프로토타입 ROUTES `to`: `settings`)
- **behavior**: **구현(정적 모킹).** 프로토타입 — 소셜 IDP 연결 관리: 카카오(연결됨 · 해제), 구글·애플(연결). "마지막 로그인 수단은 해제할 수 없어요 — 먼저 비밀번호를 설정해주세요" 가드 문구. 현 상태 — FE `LinkedAccountsPage.vue` + 라우트 구현 완료. **BE 엔드포인트 부재**: `AuthIdentity` 도메인은 있으나 연결/해제 REST 미노출(§5 BE wiring 범위 외). IDP 목록 하드코딩 목업.
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=모킹** — FE☑(`LinkedAccountsPage.vue` 구현, 하드코딩 목업 IDP) · BE☐(`AuthIdentity` 연결/해제 엔드포인트 부재). "마지막 수단 해제 차단" 정책은 실 BE 연동 시 서버 검증 필요.
- **구조 요약** (추출 `docs/prototype/structure/setLinked.json` · 캡처 `captures/setLinked-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 연결된 계정" → 안내("소셜 계정을 연결하면 더 빠르게 로그인…") → K 카카오(nyamnyam@kakao.com · 연결됨 · 해제) → G 구글(연결) → 애플(연결) → 가드 문구("마지막 로그인 수단은 해제할 수 없어요. 먼저 비밀번호를 설정해주세요.").
  - **web 아웃라인**: 크롬(`🔒 …/me/settings`) → 공통 헤더 → 브레드크럼(`마이 › 설정 › 연결된 계정`) → 동일 구성.
  - **인터랙티브(tap)**: app 4 — 뒤로 / 해제(카카오) / 연결(구글) / 연결(애플). web 21 — 글로벌 nav + 해제·연결.
- **구현 매핑**:
  - **가져갈 영역**: (계획) IDP 행(아이콘 + provider + 상태) + 연결/해제 토글 + 마지막 수단 가드 안내.
  - **frontend 경로**: 빌드 시 신설(예: `features/me/pages/LinkedAccountsPage.vue`) · 카카오 연동은 `features/auth/kakao.ts` 재사용 · BE는 `AuthIdentity` 기반 신규 엔드포인트 필요.
  - **프로토타입 대비 델타**:
    - [PLANNED] **연결/해제 기능 미구현** — FE 정적 UI는 구현됐으나 BE 연결/해제 엔드포인트(`/me/identities` 등) 부재. 현 구현은 하드코딩 목업 IDP 목록(캡처 기준 정합 필요).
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
    - [FUNCTIONAL] **신체정보 인라인 편집** #44에서 구현 완료 — 키/현재/목표 `Input`(number), 저장 시 `PATCH /me/body`. **슬라이더·그램↔비율 자동 연동** 미구현(스트레치 범위 외).
    - [FUNCTIONAL] **"추천값으로 리셋" 버튼** #44에서 `POST /me/goal/preview` 재연결 완료.
    - [LAYOUT] 웹 split 미구현(단일 반응형 컬럼). 브레드크럼 `마이 › 설정 › 목표 다시 설정` 구현 완료(#44 공통 델타).

---

### setExport — 설정 · 데이터 내보내기

- **prototype.id**: `setExport`
- **prototype label**: └└ 설정 · 데이터 내보내기
- **app component**: `SettingsExportV1` (ROUTES `app`)
- **web component**: `WebSettingsExport` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/ExportDataPage.vue` ✅
- **route**: `/me/settings/export` (`name: me-settings-export`) — 설정 허브([settings](#settings)) "데이터 내보내기" 행 라우트 연결됨
- **transitions**:
  - → [settings](#settings) — (계획) 뒤로 → 설정 허브
  - (프로토타입 ROUTES `to`: `settings`)
- **behavior**: **구현(정적 모킹).** 프로토타입 — 내보낼 데이터 선택(식사 기록·사진·내 영상/레시피·통계/리포트 체크) + 파일 형식(CSV 엑셀 / JSON 백업용 / ZIP 사진 포함) + "데이터 준비에는 최대 24시간… 완료되면 이메일로 다운로드 링크" 안내 → 내보내기 요청. 현 상태 — FE `ExportDataPage.vue` + 라우트 구현 완료. **BE 비동기 export 작업 엔드포인트 부재**(§5 BE wiring 범위 외). 데이터 범위·형식 선택 하드코딩 UI.
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=모킹** — FE☑(`ExportDataPage.vue` 구현, 하드코딩 선택 UI) · BE☐(비동기 export 엔드포인트 부재). 실 내보내기 기능은 비동기 작업 + 이메일 알림 인프라 필요.
- **구조 요약** (추출 `docs/prototype/structure/setExport.json` · 캡처 `captures/setExport-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 내 데이터 내보내기" → 안내("기록한 데이터를 파일로… 준비되면 이메일로 링크") → 내보낼 데이터(✓ 식사 기록 1,284개 / ✓ 사진 96장·약 240MB / 내 영상·레시피 12편 / ✓ 통계·리포트 14건) → 파일 형식(CSV 엑셀 / JSON 백업용 / ZIP 사진 포함) → ℹ 24시간 안내 → 내보내기 요청.
  - **web 아웃라인**: 크롬(`🔒 …/me/settings`) → 공통 헤더 → 브레드크럼(`마이 › 설정 › 내 데이터 내보내기`) → 동일 구성(형식 설명 더 상세).
  - **인터랙티브(tap)**: app 2 — 뒤로 / 내보내기 요청. web 26 — 글로벌 nav + 데이터 체크 4 / 형식 3 / 내보내기 요청.
- **구현 매핑**:
  - **가져갈 영역**: (계획) 데이터 범위 체크리스트 + 파일 형식 선택 + 내보내기 요청 + 비동기 안내.
  - **frontend 경로**: 빌드 시 신설(예: `features/me/pages/DataExportPage.vue`) · BE 비동기 export 작업 + 다운로드 링크 발송 신규 필요.
  - **프로토타입 대비 델타**:
    - [PLANNED] **실제 내보내기 기능 미구현** — FE 선택 UI는 구현됐으나 BE 비동기 export 작업·다운로드 링크 발송 엔드포인트 부재. 현 구현은 하드코딩 선택 UI(캡처 기준 정합 필요).
    - 설정 허브 "데이터 내보내기" 행은 비활성 placeholder.

---

### setTerms — 설정 · 이용약관

- **prototype.id**: `setTerms`
- **prototype label**: └└ 설정 · 이용약관
- **app component**: `SettingsTermsV1` (ROUTES `app`)
- **web component**: `WebSettingsTerms` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/TermsOfServicePage.vue` ✅
- **route**: `/me/settings/terms` (`name: me-settings-terms`) — 설정 허브([settings](#settings))에 항목·라우트 연결됨
- **transitions**:
  - → [settings](#settings) — (계획) 뒤로 → 설정 허브
  - (프로토타입 ROUTES `to`: `settings`)
- **behavior**: **구현(정적 콘텐츠).** 프로토타입 — 정적 이용약관 문서(시행일 + 제1~6조: 목적·정의·약관 효력 및 변경·서비스 제공·회원 의무·책임의 한계, 문의 privacy@nyamnyam.app), 스크롤 본문. 현 상태 — FE `TermsOfServicePage.vue` + 라우트 구현 완료(정적 약관 섹션 배열). BE 불요. 설정 허브에 항목 연결됨.
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=실동작** — FE☑(`TermsOfServicePage.vue` 정적 약관) · BE 불요(`—`). 설정 허브에 항목 연결됨.
- **구조 요약** (추출 `docs/prototype/structure/setTerms.json` · 캡처 `captures/setTerms-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 이용약관" → "최종 업데이트·시행일: 2026년 3월 1일" → 본문(제1조 목적 / 제2조 정의 / 제3조 약관의 효력 및 변경 / 제4조 서비스의 제공 / 제5조 회원의 의무 / 제6조 책임의 한계) → 문의 privacy@nyamnyam.app.
  - **web 아웃라인**: 크롬(`🔒 …/me/settings`) → 공통 헤더 → 브레드크럼(`마이 › 설정 › 이용약관`) → 동일 본문(web은 제6조 콘텐츠 저작권 + 제7조 책임의 한계로 1개 더 분화).
  - **인터랙티브(tap)**: app 1 — 뒤로. web 18 — 글로벌 nav + 뒤로.
- **구현 매핑**:
  - **가져갈 영역**: (계획) 정적 약관 본문 + 시행일 헤더 + 스크롤.
  - **frontend 경로**: 빌드 시 신설(예: `features/me/pages/TermsPage.vue` 또는 정적 마크다운). BE 불요.
  - **프로토타입 대비 델타**:
    - [COSMETIC] **약관 조항 수 차이(app 6조 ↔ web 7조)** — 구현 최종 약관 텍스트 확정 필요.

---

### setPrivacy — 설정 · 개인정보 처리방침

- **prototype.id**: `setPrivacy`
- **prototype label**: └└ 설정 · 개인정보 처리방침
- **app component**: `SettingsPrivacyV1` (ROUTES `app`)
- **web component**: `WebSettingsPrivacy` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/PrivacyPolicyPage.vue` ✅
- **route**: `/me/settings/privacy` (`name: me-settings-privacy`) — 설정 허브([settings](#settings))에 항목·라우트 연결됨
- **transitions**:
  - → [settings](#settings) — (계획) 뒤로 → 설정 허브
  - (프로토타입 ROUTES `to`: `settings`)
- **behavior**: **구현(정적 콘텐츠).** 프로토타입 — 정적 개인정보 처리방침 문서(시행일 + 1~6항: 수집 항목·이용 목적·보유 기간·제3자 제공·이용자의 권리·안전성 확보 조치, 문의 privacy@nyamnyam.app), 스크롤 본문. 현 상태 — FE `PrivacyPolicyPage.vue` + 라우트 구현 완료(정적 처리방침 섹션 배열). BE 불요. 설정 허브에 항목 연결됨. 본문 中 "설정 > 내 데이터 내보내기"를 통한 데이터 사본 권리를 명시 — [setExport](#setexport)와 연동 예정.
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=실동작** — FE☑(`PrivacyPolicyPage.vue` 정적 처리방침) · BE 불요(`—`). 설정 허브에 항목 연결됨.
- **구조 요약** (추출 `docs/prototype/structure/setPrivacy.json` · 캡처 `captures/setPrivacy-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 개인정보 처리방침" → "최종 업데이트·시행일: 2026년 3월 1일" → 본문(1. 수집 항목[필수 이메일·비밀번호·닉네임 / 선택 사진·신체정보·기록 / 자동수집 로그] / 2. 이용 목적 / 3. 보유 및 이용 기간 / 4. 제3자 제공 / 5. 이용자의 권리 / 6. 안전성 확보 조치) → 문의 privacy@nyamnyam.app.
  - **web 아웃라인**: 크롬(`🔒 …/me/settings`) → 공통 헤더 → 브레드크럼(`마이 › 설정 › 개인정보 처리방침`) → 동일 본문.
  - **인터랙티브(tap)**: app 1 — 뒤로. web 18 — 글로벌 nav + 뒤로.
- **구현 매핑**:
  - **가져갈 영역**: (계획) 정적 처리방침 본문 + 시행일 헤더 + 스크롤.
  - **frontend 경로**: 빌드 시 신설(예: `features/me/pages/PrivacyPage.vue` 또는 정적 마크다운). BE 불요.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **"내 데이터 내보내기" 권리 항목** — [setExport](#setexport) BE 구현과 함께 정합 확인 필요.

---

### photos — 내 사진

- **prototype.id**: `photos`
- **prototype label**: 내 사진
- **app component**: `PhotosV1` (ROUTES `app`)
- **web component**: `WebV9` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/MyPhotosPage.vue` ✅
- **route**: `/me/photos` (`name: me-photos`) — 마이 허브([mypage](#mypage)) "내 사진" 탭 라우트 연결됨
- **transitions**:
  - → [mypage](#mypage) — (계획) 뒤로/탭 → 마이 허브
  - (계획) 사진 탭 → 끼니 상세([photoAnalysis](capture.md#photoanalysis) 계열) — ROUTES `to`엔 미선언
  - (프로토타입 ROUTES `to`: `mypage`)
- **behavior**: **구현(모킹).** 프로토타입 — 기록한 끼니 사진을 최근순 그리드로(상단 "312장" 카운트), 사진 탭 → 해당 끼니 상세. 현 상태 — FE `MyPhotosPage.vue` + 라우트 구현 완료. **전용 사진 목록 엔드포인트 부재** → 홈 끼니 API(`GET /meals` 14일) 우회 사용. 마이 허브 "내 사진" 탭 라우트 연결됨.
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=모킹** — FE☑(`MyPhotosPage.vue` 구현, 홈 끼니 API 우회) · BE☐(전용 사진 목록 엔드포인트 부재). 마이 허브 "내 사진" 탭 연결됨. 전용 BE 구현 시 API 교체 필요.
- **구조 요약** (추출 `docs/prototype/structure/photos.json` · 캡처 `captures/photos-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "마이 `⚙`" → 프로필(냠냠러 · 🔥 32일 연속) → 가로 탭(통계/**내 사진**(활성)/저장/내 영상/스토리) → "최근순" + "312장" → 사진 그리드(3열 라운드 썸네일) → TabBar.
  - **web 아웃라인**: 크롬(`🔒 …/me/photos`) → 공통 헤더 → 좌측 프로필 사이드바(냠냠러 · **내 사진 96**(활성)/저장 46/내 영상 12/스토리 24/설정) → 브레드크럼(`마이 › 내 사진`) → "내 사진" + "총 312장 · 최근순" → 4열 사진 그리드.
  - **인터랙티브(tap)**: app 38 — `⚙` / 탭 5 / 사진 셀 다수 / TabBar 4. web 76 — 글로벌 nav · 검색 · 액션 / 사이드바 메뉴 / 사진 셀 다수.
- **구현 매핑**:
  - **가져갈 영역**: (계획) 사진 그리드(최근순) + 사진 수 카운트 + 사진 탭 → 끼니 상세.
  - **frontend 경로**: 빌드 시 신설(예: `features/me/pages/PhotosPage.vue`) · 사진/끼니는 끼니 기록 API(`features/meals` 또는 `GET /meals`) 의존 · `UserAvatar`·서브 네비는 `MyHubPage`와 공유.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **사진 목록 전용 BE 엔드포인트 미구현** — 홈 끼니 API(`GET /meals` 14일) 우회. 전용 엔드포인트 구현 시 교체 필요(캡처 기준 최근순 그리드 + 총 카운트 정합).
    - [FUNCTIONAL] 연속 기록 배지(🔥 32일)·탭 카운트(96장) 미구현.

---

### saved — 저장한 레시피

- **prototype.id**: `saved`
- **prototype label**: 저장한 레시피
- **app component**: `SavedV1` (ROUTES `app`)
- **web component**: `WebV8` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/SavedRecipesPage.vue` ✅
- **route**: `/me/saved` (`name: me-saved`, `meta: { chrome, variant:'back', title:'저장한 레시피' }`)
- **transitions**:
  - → [detail](main.md#detail) — 레시피 카드 탭 → `router.push('/recipes/{id}')`
  - → [feed](main.md#feed) — 빈 상태 "레시피 탐색" CTA → `router.push('/feed')`
  - ← [mypage](#mypage) — 마이 허브 "저장" 탭/모바일 TabBar 마이 탭으로 진입(back 크롬)
  - (프로토타입 ROUTES `to`: `detail` · `mypage`)
- **behavior**: 저장 목록 — `meService.getSaved`(`GET /me/saved`), `useRecipeList` 재사용(feed와 동일한 카드 그리드 `grid-cols-2 → md:3 → lg:4`). 정렬 3종 — 최근 저장순(`recent`, 기본)/저장 많은 순(`popular`)/조리시간 짧은 순(`shortest`); `<select>`로 전환. **정렬 상태는 라우트 query `?sort=`가 단일 진실 소스**(기본값 `recent`는 query·파라미터 모두 생략 → feed B2-3 가이드 동일) → 뒤로가기·새로고침 복원. `route.query` watch는 `route.name==='me-saved'`일 때만 `reload()`(다른 라우트로 떠나는 중의 query 변화로 인한 불필요 요청 방지). cursor 무한 스크롤(`useIntersectionObserver` 센티널 → `loadMore`). 상태별 표시 — 로딩 "불러오는 중…" · 에러 "저장한 레시피를 불러오지 못했습니다." + "다시 시도"(`reload`) · 빈 목록 "저장한 레시피가 없어요." + "레시피 탐색" CTA(`/feed`). 필터는 미지원(백엔드 §14 — 정렬만). KeepAlive 없음 → 상세에서 저장 해제 후 back 복귀 시 재마운트 1페이지부터 재조회로 동기화(별도 코드 없음).
- **QA TODO**:
  - 목록 로딩/빈/에러 ✅ — `aria-live="polite"` 영역, 에러 시 "다시 시도", 빈 목록 시 "레시피 탐색" CTA(`/feed`)
  - 무한 스크롤 ✅ — `useRecipeList`의 single-flight·stale 응답 폐기 가드 + `useIntersectionObserver` 센티널 + `next_cursor`
  - 정렬 query SoT ✅ — `?sort=`만 진실 소스(기본 `recent`는 생략), `router.replace`로 갱신, watch 가드(`me-saved`)
  - 진입 동선 ✅ — 마이 허브(`/me`) "저장" 탭 + 모바일 TabBar 마이 탭, 직접 URL 의존 제거
  - **반영=실동작** — `GET /me/saved`(`SavedRecipeListController`) 실재, `RecipeCard`→상세도 실 라우트.
- **구조 요약** (추출 `docs/prototype/structure/saved.json` · 캡처 `captures/saved-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "마이 `⚙`" → 프로필(냠냠러 · 🔥 32일 연속) → 가로 탭(통계/내 사진/**저장**(활성)/내 영상/스토리) → "정렬 최근 저장순 ▾" → 레시피 카드(썸네일+재생시간 `▶4:32`, 제목, `@chef_jun · 520kcal · 12분`, 🔖 저장 아이콘) 목록 → TabBar.
  - **web 아웃라인**: 크롬(`🔒 …/me/saved`) → 공통 헤더 → 좌측 프로필 사이드바(**저장 46**(활성)) → 브레드크럼(`마이 › 저장`) → "저장한 레시피" + "정렬 최근 저장순 ▾" → 4열 카드 그리드(재생시간 배지 + 우상단 🔖 저장 아이콘).
  - **인터랙티브(tap)**: app 18 — `⚙` / 탭 5 / 정렬 / 카드 6 / TabBar 4. web 29 — 글로벌 nav · 검색 · 액션 / 사이드바 / 정렬 / 카드 다수.
- **구현 매핑**:
  - **가져갈 영역**: 정렬 `<select>` + `RecipeCard` 그리드 + 로딩/빈/에러 상태 + cursor 무한 스크롤.
  - **frontend 경로**: 뷰 `features/me/pages/SavedRecipesPage.vue` · API `features/me/api.ts`(`getSaved` · `SavedRecipeSort`) · 컴포저블 `features/recipe/composables/useRecipeList` · 컴포넌트 `features/recipe/components/RecipeCard.vue` · `shared/design-system`(`Button`).
  - **프로토타입 대비 델타**:
    - [LAYOUT] **마이 허브 탭 ↔ 독립 back 페이지** — 프로토타입은 "저장"을 마이 허브 안 가로 탭(프로필+탭 스트립+TabBar 동거)으로 렌더하나, 구현은 `variant:'back'` 독립 페이지(`/me/saved`)로 허브에서 push.
    - [FUNCTIONAL] 정렬은 `<select>` 드롭다운(프로토타입 "최근 저장순 ▾" 동일) · 필터 미지원(정렬만).
    - [LAYOUT] 브레드크럼 `마이 › 저장` #44에서 구현 완료. 웹 사이드바는 `MyHubSidebar`로 구현됨.

---

### myVideos — 내 영상

- **prototype.id**: `myVideos`
- **prototype label**: 내 영상
- **app component**: `MyVideosV1` (ROUTES `app`)
- **web component**: `WebMyVideosV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/MyVideosPage.vue` ✅ (마이 허브 탭 화면 — 프로필 헤더·가로 탭/웹 사이드바 크롬 동거, #28)
- **route**: `/me/recipes` (`name: me-recipes`, `meta: { chrome, variant:'home', title:'마이', tab:'mypage' }`)
- **transitions**:
  - → [myVideoDetail](#myvideodetail) — live/review 영상 카드 탭 → 상세(`/recipes/:id`)
  - → [importVideo](#importvideo) — "＋ 영상 가져오기" CTA → `/me/videos/import` 링크 입력(#23)
  - ↔ [mypage](#mypage) — 가로 탭/사이드바 "통계" · 하단 TabBar 마이 탭(동일 마이 표면)
  - (프로토타입 ROUTES `to`: `myVideoDetail` · `importVideo` · `mypage`)
- **behavior**: 내가 가져온 영상 카드 목록 = **마이 허브 탭 화면**(`variant:'home'`+`tab:'mypage'`, #28) — 모바일 프로필 헤더+가로 탭(`MyProfileTabs`)·웹 좌측 사이드바(`MyHubSidebar`) 크롬 동거 + `useCursorList<MyVideoListItem>` cursor 무한 스크롤(모바일 `RecipeCard layout="list"` 가로 1열·웹 카드 그리드). 카드는 `RecipeCard`(옵셔널 `status` prop 확장, 플랫폼·🔖 저장수 메타) — `live`/`review`는 정상 메타, `processing`은 `AI 분석중` 배지(accent·점멸)·메타 `—`, `failed`는 `분석 실패` 배지. 카드 탭 → `live`/`review`만 상세(`/recipes/:id`) 진입, `processing`/`failed`는 비활성(미게시/실패). "＋ 영상 가져오기"는 import 플로우(#23) `/me/videos/import`로 진입(구현 완료). 정렬 미지원(API.md §8은 cursor·limit만 — 프로토타입 "최근 저장순 ▾"는 델타). 상태별 — 로딩 "불러오는 중…" · 에러 "내 영상을 불러오지 못했습니다." + "다시 시도" · 빈 목록 "아직 가져온 영상이 없어요." + 가져오기 준비중 안내. `GET /me/recipes`는 **BE 미구현**(API.md §8 스펙만) → MSW 모킹(`setPassword` 선례, 실 BE 연결 시 코드 변경 없이 동작).
- **QA TODO**:
  - 목록 로딩/빈/에러 ✅ — `aria-live`, 에러 "다시 시도"(`reload`), 빈 목록 안내(import 준비중)
  - 무한 스크롤 ✅ — `useCursorList`(seq 가드·single-flight) + `useIntersectionObserver` 센티널 + `next_cursor`
  - status 배지 ✅ — `processing`(AI 분석중·점멸)·`failed`(분석 실패) 배지 + 메타 대체, 진입 불가
  - 진입 분기 ✅ — `live`/`review` 카드만 `/recipes/:id`, `processing`/`failed` 무동작
  - 가져오기 CTA ✅ — `/me/videos/import` 진입(import=#23 구현 완료)
  - **반영=배선 ✅(MSW 모킹)** — FE 구현 완료, BE `GET /me/recipes` 미구현이라 `frontend/src/mocks/handlers.ts` MSW 핸들러(시드 8건·live/processing/failed)만 존재. 실 BE 연결 시 코드 변경 없이 동작. **상세 `/recipes/:id`는 실 BE**(bypass) — 모킹 목록 id가 실 BE에 없으면 404(graceful).
- **구조 요약** (추출 `docs/prototype/structure/myVideos.json` · 캡처 `captures/myVideos-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "마이 `⚙`" → 프로필(냠냠러 · 내 영상 12편 · 총 저장 412) → 가로 탭(통계/내 사진/저장/**내 영상**(활성)/스토리) → "＋ 영상 가져오기 (링크)" CTA → "정렬 최근 저장순 ▾" → 영상 카드 목록(닭가슴살 데리야끼 `4:32` YouTube·480kcal·15분·🥗142 / 오늘 점심 비빔밥 `0:42` Instagram·650kcal·10분·🥗38 / `AI 분석중` 에어프라이어 두부 `6:12` YouTube·—·—·0) → TabBar.
  - **web 아웃라인**: 크롬(`🔒 …/me/videos`) → 공통 헤더 → 좌측 사이드바(**내 영상 12**(활성)) → 브레드크럼(`마이 › 내 영상`) → "내 영상 · 총 12편 · 분석중 2편" + "정렬 최근 저장순 ▾" · "편집" · "＋ 영상 가져오기" → 영상 그리드(카드별 `✎ 편집` 오버레이 · `AI 분석중` 배지).
  - **인터랙티브(tap)**: app 17 — `⚙` / 탭 5 / 가져오기 CTA / 정렬 / 카드 3+ / TabBar 4. web 27 — 글로벌 nav / 사이드바 / 정렬·편집·가져오기 / 카드 8.
- **구현 매핑**:
  - **가져갈 영역**: 영상 카드 목록/그리드(썸네일·재생시간·플랫폼·저장수) + 가져오기 CTA + 정렬 + `AI 분석중` 상태 배지.
  - **frontend 경로**: 뷰 `features/me/pages/MyVideosPage.vue` · API `features/me/api.ts`(`getMyRecipes` · `MyVideoListItem`·`MyVideoStatus`) · 컴포저블 `shared/composables/useCursorList` · 카드 `features/recipe/components/RecipeCard.vue`(옵셔널 `status`) · 라우트 `router/index.ts`(`me-recipes`) · 진입 `features/me/pages/MyHubPage.vue`(내 영상 탭) · mock `frontend/src/mocks/handlers.ts`.
  - **프로토타입 대비 델타**:
    - [LAYOUT] **마이 허브 탭 화면 정합 완료(#28)** — `variant:'home'`+`tab:'mypage'`, `MyProfileTabs`/`MyHubSidebar` 크롬 공유. 모바일 가로 카드 1열·웹 카드 그리드.
    - [FUNCTIONAL] **정렬 미지원**(API.md §8 cursor·limit만) → "최근 저장순" 단일·비활성. 프로필 "12편·총 저장 412"·연속 기록(🔥)·사이드바 카운트는 BE 미보유 → 더미.
    - [FUNCTIONAL] **가져오기 CTA 활성**(→`/me/videos/import`, #23 구현) · 웹 카드별 **`✎ 편집` 오버레이** #44에서 구현 완료 — `live`/`review` 카드 우상단, `@click.stop` → `/me/videos/:id/edit`. `GET /me/recipes` BE 부재 → MSW 모킹.

---

### myVideoDetail — 내 영상 상세 (레시피)

- **prototype.id**: `myVideoDetail`
- **prototype label**: └ 내 영상 상세 (레시피)
- **app component**: `MyVideoDetailV1` (ROUTES `app`)
- **web component**: `MyVideoDetailWebV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/recipe/pages/RecipeDetailPage.vue` 재사용 ✅ (detail과 동일 컴포넌트 + is_owner 소유자 액션)
- **route**: `/recipes/:id` 재사용 (내 영상 목록에서 진입 — 별도 라우트 신설 안 함)
- **transitions**:
  - → [myVideoDetailChapter](#myvideodetailchapter) · [myVideoDetailNutrition](#myvideodetailnutrition) — 탭 전환(서브탭, 라우트 없음 — `detail` 동형)
  - → [importVideo3](#importvideo3) — `✎ 수정` 버튼 → 등록 후 수정 허브
  - → [myVideos](#myvideos) — `←` 뒤로 → 내 영상 목록
  - (프로토타입 ROUTES `to`: `myVideoDetailChapter` · `myVideoDetailNutrition` · `importVideo3` · `myVideos`)
- **behavior**: 내 영상 상세 = 일반 레시피 상세([detail](main.md#detail)) **`RecipeDetailPage` 재사용**(별도 컴포넌트 신설 안 함) — 영상 플레이어 + 제목 + 저장 토글 + 3탭(레시피/따라 만들기/영양) + 챗봇 FAB. 여기에 **`is_owner` 게이트 소유자 액션** 추가: `🗑 삭제`(`DELETE /recipes/{id}`, BE 실재 → `BottomSheet` 확인 → 뒤로 복귀(딥링크처럼 back 엔트리 없으면 `/me/recipes`); 목록 복귀 시 재마운트 재조회 · 삭제 중 param 전환 race 가드) + `✎ 수정`(→ `/me/videos/:id/edit` 수정 허브, #23 구현). 소유자 액션은 **모바일 헤더 우측 teleport + 웹 본문 우상단 인라인**(#app-header-slot이 md:hidden, #28). 비소유 진입점(피드 등)은 미노출. 저장 토글은 `🍴 레시피 저장`(aria-pressed) + 🔖 저장수 pill, `↗ 공유`(Web Share API→클립보드 폴백). 상세/챕터 BE(`GET /recipes/{id}`·`/chapters`, `RecipeController`)는 실재. `✨ AI 요약` 배너·영양 칩·메타줄 #28 구현(조회수는 BE 미보유 생략).
- **QA TODO**:
  - 상세 재사용 ✅ — `detail`([detail](main.md#detail)) 그대로, 내 영상 목록(`live`/`review`)에서 `/recipes/:id` 진입
  - 소유자 액션 ✅ — 모바일 헤더 teleport+웹 본문 인라인. is_owner면 🗑삭제(`DELETE /recipes/{id}` → 확인 시트 → 뒤로/`/me/recipes` fallback) + ✎수정(→`/me/videos/:id/edit`, #23 구현). 삭제 중 param 전환 race 가드 + 레시피 전환 시 시트 상태 reset
  - **반영=실동작** — `GET /recipes/{id}`·`/chapters`·`DELETE /recipes/{id}`(`RecipeController`) 실재. ✎수정 → `/me/videos/:id/edit`(#23 구현 완료).
- **구조 요약** (추출 `docs/prototype/structure/myVideoDetail.json` · 캡처 `captures/myVideoDetail-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "← 내 영상" + `✎ 수정` `🗑 삭제` → 영상 플레이어(`▶`) → 제목(닭가슴살 데리야끼 덮밥) · 🥗142 → "내가 올린 영상 · 4:32 · 조회 12.4만" → 칩(480 kcal / 단백 32g / 15분) → `🍴 레시피 저장`·`↗ 공유` → 탭(레시피/따라 만들기/영양) → `✨ AI 요약` 재료(1인분: 닭가슴살 150g·양파 1/2·데리야끼 소스 3큰술·밥 1공기·쪽파·통깨) · 만드는 법 → 츄츄츄 챗봇 FAB.
  - **web 아웃라인**: 크롬(`🔒 …/me/videos/{id}`) → 공통 헤더 → 브레드크럼(`마이 › 내 영상`) → 2단(좌: 영상 플레이어 + 제목·🥗142 + 메타 + 칩[+난이도:쉬움] + 레시피 저장·공유 / 우: 탭 + `✨ AI 요약`(재료·만드는 법 1~4)) → `✎ 수정`·`🗑 삭제` 우상단.
  - **인터랙티브(tap)**: app 9 — 뒤로 / 수정 / 삭제 / 탭 3 / 레시피 저장 / 공유. web 17 — 글로벌 nav / 수정·삭제 / 탭 3 / 저장·공유.
- **구현 매핑**:
  - **가져갈 영역**: 영상 플레이어 + 저장수/메타 + 영양 칩 + 레시피 저장·공유 + 3탭 + `✨ AI 요약`(재료·만드는 법) + 소유자 수정/삭제.
  - **frontend 경로**: 빌드 시 신설 · 레시피 상세 컴포넌트(`features/recipe/...`) 재사용 · `GET /recipes/{id}`·`/chapters`(실재) 의존 · `✎ 수정` → `importVideo3` 편집 허브 · 삭제 `DELETE /recipes/{id}`.
  - **프로토타입 대비 델타**:
    - [LAYOUT] **`RecipeDetailPage` 재사용** — 별도 라우트/컴포넌트 없이 `/recipes/:id`로 충족(소유자면 액션 노출).
    - [FUNCTIONAL] **✎ 수정 활성**(→`/me/videos/:id/edit`, #23 구현). `✨ AI 요약` 배너·🔖 저장수·메타줄·영양 칩·`🍴 레시피 저장`/`↗ 공유`·소유자 액션(모바일 헤더 teleport+웹 본문 인라인, race-guard) #28 정합 완료. 조회수 BE 미보유 생략 · 웹 split(좌영상/우정보) 미구현.

---

### myVideoDetailChapter — 내 영상 · 따라 만들기

- **prototype.id**: `myVideoDetailChapter`
- **prototype label**: └└ 내 영상 · 따라 만들기
- **app component**: `MyVideoDetailChapterV1` (ROUTES `app`)
- **web component**: `MyVideoDetailWebChapter` (ROUTES `web`)
- **vue file**: `frontend/src/features/recipe/pages/detail/DetailChapterTab.vue` 재사용 ✅ (상세 내 "따라 만들기" 탭)
- **route**: `/recipes/:id` 내 탭(라우트 없음 — `detailChapter` 동형, 로컬 탭 상태)
- **transitions**:
  - → [myVideoDetail](#myvideodetail) · [myVideoDetailNutrition](#myvideodetailnutrition) — 탭 전환
  - → [importVideo3](#importvideo3) — `✎ 수정`
  - (프로토타입 ROUTES `to`: `myVideoDetail` · `myVideoDetailNutrition` · `importVideo3`)
- **behavior**: 내 영상 상세의 "따라 만들기" 탭 = 일반 상세 따라 만들기 탭([detailChapter](main.md#detailchapter)) **`DetailChapterTab` 재사용**. 안내문 + 챕터 썸네일 리스트(탭 첫 진입 시 `GET /recipes/{id}/chapters` lazy 로드, `thumbnail_url` null→폴백) + 현재 구간(`start_sec ≤ startSec < end_sec`) `▶ 재생중` 강조 + 챕터 탭 → 영상 seek 연동(iframe `start` 파라미터 교체). 챕터 BE(`GET /recipes/{id}/chapters`, `RecipeController`) 실재.
- **QA TODO**:
  - 챕터 탭 재사용 ✅ — `DetailChapterTab`(lazy 로드·seek 연동) 그대로
  - **반영=실동작** — `GET /recipes/{id}/chapters`(`RecipeController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/myVideoDetailChapter.json` · 캡처 `captures/myVideoDetailChapter-{app,web}.png`):
  - **app 아웃라인**: "← 내 영상" + `✎ 수정` `🗑 삭제` → 영상 플레이어(챕터 캡션 "CH 2 …" + seek 바 0:38/4:32) → 제목·🥗142·메타·칩·저장/공유 → 탭(레시피/**따라 만들기**(활성)/영양) → 안내문 → 챕터 리스트(썸네일+타임스탬프+제목, 현재 구간 `▶재생중`) → 챗봇 FAB.
  - **web 아웃라인**: `myVideoDetail` web 미러 — 우측 패널 탭만 "따라 만들기"(챕터 리스트 + seek 연동)로 전환.
  - **인터랙티브(tap)**: app 9 — 뒤로 / 수정·삭제 / 탭 3 / 챕터 seek 다수. web 25 — 글로벌 nav / 수정·삭제 / 탭 / 챕터 다수.
- **구현 매핑**:
  - **가져갈 영역**: 챕터 리스트(썸네일·타임스탬프·재생중 표시) + 챕터 탭 → 영상 seek 연동.
  - **frontend 경로**: 빌드 시 신설 · 상세 따라 만들기 탭 컴포넌트 재사용 · `GET /recipes/{id}/chapters`(실재) 의존.
  - **프로토타입 대비 델타**:
    - [LAYOUT] **`DetailChapterTab` 재사용** — `myVideoDetail`(detail 재사용)의 탭으로 충족. 안내문·`▶ 재생중` 강조·챕터 썸네일 #28 구현.
    - [FUNCTIONAL] 소유자 수정/삭제 액션은 상세(myVideoDetail) 영역 공유.

---

### myVideoDetailNutrition — 내 영상 · 영양

- **prototype.id**: `myVideoDetailNutrition`
- **prototype label**: └└ 내 영상 · 영양
- **app component**: `MyVideoDetailNutritionV1` (ROUTES `app`)
- **web component**: `MyVideoDetailWebNutrition` (ROUTES `web`)
- **vue file**: `frontend/src/features/recipe/pages/detail/DetailNutritionTab.vue` 재사용 ✅ (상세 내 "영양" 탭)
- **route**: `/recipes/:id` 내 탭(라우트 없음 — `detailNutrition` 동형, 로컬 탭 상태)
- **transitions**:
  - → [myVideoDetail](#myvideodetail) · [myVideoDetailChapter](#myvideodetailchapter) — 탭 전환
  - → [importVideo3](#importvideo3) — `✎ 수정`
  - (프로토타입 ROUTES `to`: `myVideoDetail` · `myVideoDetailChapter` · `importVideo3`)
- **behavior**: 내 영상 상세의 "영양" 탭 = 일반 상세 영양 탭([detailNutrition](main.md#detailnutrition)) **`DetailNutritionTab` 재사용** — "1인분 영양성분" 표(라벨/값+단위/막대/%) + "1일 권장량 대비 %"(식약처 RDA 클라 계산, #28)(`GET /recipes/{id}` 응답의 `nutrition`). 영양 BE 실재.
- **QA TODO**:
  - 영양 탭 재사용 ✅ — `DetailNutritionTab`(1인분 표·막대·1일 권장량 % #28)
  - **반영=실동작** — `GET /recipes/{id}`(영양 포함, `RecipeController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/myVideoDetailNutrition.json` · 캡처 `captures/myVideoDetailNutrition-{app,web}.png`):
  - **app 아웃라인**: "← 내 영상" + `✎ 수정` `🗑 삭제` → 영상 플레이어 → 제목·칩·저장/공유 → 탭(레시피/따라 만들기/**영양**(활성)) → "1인분 영양성분" + "1일 권장량 대비 %" → 영양 표(칼로리 480 kcal·24% / 탄수화물 52 g / 단백질 32 g · 막대) → 챗봇 FAB.
  - **web 아웃라인**: `myVideoDetail` web 미러 — 우측 패널 탭만 "영양"(영양 표)로 전환.
  - **인터랙티브(tap)**: app 9 — 뒤로 / 수정·삭제 / 탭 3 / 저장·공유. web 17 — 글로벌 nav / 수정·삭제 / 탭 / 저장·공유.
- **구현 매핑**:
  - **가져갈 영역**: 1인분 영양성분 표 + 1일 권장량 대비 % 막대.
  - **frontend 경로**: 빌드 시 신설 · 상세 영양 탭 컴포넌트 재사용 · `GET /recipes/{id}`(영양 포함, 실재) 의존.
  - **프로토타입 대비 델타**:
    - [LAYOUT] **`DetailNutritionTab` 재사용** — `myVideoDetail`의 탭으로 충족.
    - [FUNCTIONAL] **1일 권장량 대비 % 구현 완료(#28)** — 식약처 RDA(kcal2000·탄324·단55·지54) 클라 계산·막대(일반 상세 영양 탭과 동일, main.md#detailNutrition). 미량성분·grams 편집 재계산은 미구현(BE 부재).

---

### importVideo — 영상 가져오기 (링크 입력)

- **prototype.id**: `importVideo`
- **prototype label**: └ 영상 가져오기 (링크 입력)
- **app component**: `UploadV1` (ROUTES `app`)
- **web component**: `WebImportV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/videos/ImportVideoPage.vue`
- **route**: `/me/videos/import` (name `me-video-import`, 보호) · [myVideos](#myvideos) "＋ 영상 가져오기"에서 진입
- **transitions**:
  - → [importVideo2](#importvideo2) — "등록하기" CTA → 진행 중(폴링)
  - (프로토타입 ROUTES `to`: `importVideo2`)
- **behavior**: **구현 완료(#23).** 프로토타입 — 링크 입력 단계. 플랫폼 탭(Instagram Reels / YouTube) + URL 입력(클립보드 붙여넣기) + 옵션(AI 자동 추출 토글 · 공개 범위) + 비동기 등록 안내 + 등록 버튼. 등록 시 **`POST /my-recipes/import`**(body `{ source:"youtube", source_url }`) → `{ recipe_id, status:"processing" }` 즉시 반환 → 진행 화면으로. 현 상태 — **실 BE**(`MyRecipeController`, ujk merge `feat/ujk/recipe-import`) — youtube 전용(instagram 400)·중복 URL 409(RECIPE_URL_DUPLICATE). dev/테스트는 추출 파이프라인 미동작이라 MSW 모킹. ⚠️ 구 spec의 "BE 미구현"·develop `POST /videos/import`는 stale → 정정.
- **QA TODO**:
  - **반영=실동작** — FE☑(`ImportVideoPage`) · BE☑(`POST /my-recipes/import`). youtube 전용(Instagram 탭 준비중 비활성)·`extractYoutubeId` 검증·409 중복 가드. dev=MSW(`POST /my-recipes/import`).
- **구조 요약** (추출 `docs/prototype/structure/importVideo.json` · 캡처 `captures/importVideo-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "× 내 영상 가져오기" + 도움말 → 플랫폼 탭(Instagram Reels / YouTube) → URL 입력 + 붙여넣기 → 옵션(✨ AI 자동 추출 토글 · 공개 범위) → 비동기 등록 안내 → "등록" 버튼.
  - **web 아웃라인**: 크롬 → 공통 헤더 → 동일 폼(메인 스크롤 영역).
  - **인터랙티브(tap)**: app 2 — 닫기 / 등록. web 12 — 글로벌 nav + 플랫폼 탭·토글·등록.
- **구현 매핑**:
  - **가져갈 영역**: 플랫폼 선택 탭 + URL 입력(붙여넣기) + AI 자동 추출 토글 + 등록 CTA.
  - **frontend 경로**: 빌드 시 신설(예: `features/videos/pages/ImportVideoPage.vue`) · `POST /my-recipes/import`(신규 BE) 의존.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] 옵션(AI 자동추출 ON·공개 범위)은 대응 API 필드가 없어 **표시 전용**(캡처 정합). 붙여넣기=`navigator.clipboard.readText`.
    - [FUNCTIONAL] 기본 플랫폼 = YouTube(BE youtube 전용) · Instagram 탭은 "준비중" 비활성(캡처는 Instagram 기본 선택). 웹은 동일 폼(중앙 정렬).

---

### importVideo2 — 영상 가져오기 (진행 중)

- **prototype.id**: `importVideo2`
- **prototype label**: └ 영상 가져오기 (진행 중)
- **app component**: `UploadV2` (ROUTES `app`)
- **web component**: `WebImportV2` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/videos/ImportProgressPage.vue`
- **route**: `/me/videos/import/:id` (name `me-video-import-progress`, 보호) — 등록 후 진행 화면(recipeId 주소화)
- **transitions**:
  - → [importVideo3](#importvideo3) — 완료(`status:review`) 시 `router.replace`로 등록 후 수정으로
  - → [myVideos](#myvideos) — "취소"/"목록으로"(폴링 stop, 백그라운드 진행)
  - (프로토타입 ROUTES `to`: `importVideo3` · `myVideos`)
- **behavior**: **구현 완료(#23).** 프로토타입 — 등록 진행 화면. 원형 진행률(30%) + "등록 중입니다" + 진행 단계 리스트(✓ 다운로드 완료 / ✓ 음성·자막 완료 / · AI 분석 중 / 영양 대기 / 게시 대기) + 취소·"목록으로" 버튼. **ASYNC 폴링** — `GET /my-recipes/{recipeId}/status` 1.5~2초 간격 → `{ status, stage? }`; `stage`(transcript/ai)는 **DB 미저장 휘발성 진행률**(워커 캐시, 표시 전용). 공용 `useAsyncJob`(`shared/composables`) `resume`로 폴링(stale 콜백 가드·backoff·연속오류 허용 재사용), `statusFn` 부수효과로 `stage` ref 캡처. 현 상태 — **실 BE**(`MyRecipeController`); dev/테스트는 MSW 모킹.
- **QA TODO**:
  - **반영=실동작** — FE☑(`ImportProgressPage`) · BE☑(`GET /my-recipes/{id}/status`). review/live→done→수정 허브 replace, failed→실패 UI(자막없음/요리영상아님 힌트), recipeId 주소화로 재진입 시 resume. dev=MSW(transcript→ai→review 전이).
- **구조 요약** (추출 `docs/prototype/structure/importVideo2.json` · 캡처 `captures/importVideo2-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "× 등록 중" → 원형 진행(30%) → "등록 중입니다" → 진행 단계 리스트(다운로드 ✓ / 음성·자막 ✓ / AI 분석 중 · / 영양 대기 / 게시 대기) → "취소" · "목록으로" 버튼.
  - **web 아웃라인**: 크롬 → 공통 헤더 → 동일 진행 카드.
  - **인터랙티브(tap)**: app 2 — 취소 / 목록으로. web 동형.
- **구현 매핑**:
  - **가져갈 영역**: 원형 진행률 + 단계 체크리스트(`stage`) + 취소/목록 이동.
  - **frontend 경로**: 빌드 시 신설 · `GET /my-recipes/{id}/status` 폴링(신규 BE) 의존.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **stage 5↔2 근사 매핑** — 프로토타입 5단계(다운로드/자막/AI/영양/게시)를 BE 2단계(`transcript`→`ai`)에 근사 표시(다운로드+자막→transcript, AI+영양→ai, 게시→review). 진행률 %는 단계 기반 coarse 값.
    - [FUNCTIONAL] 진행 `stage`는 캐시 휘발성(영속 X) · `status`만 `review`로 전환 시 수정 화면 진입.
    - [IMPROVE] **param 재사용 가드(adversarial-review 반영)**: `numericId` watch(immediate)로 id 변경마다 `reset`+`resume`, 완료 이동은 현재 param 이 아닌 완료된 `job.id` 기준(이전 job 완료가 새 id 화면으로 누수 방지).

---

### importVideo3 — 영상 가져오기 (등록 후 수정)

- **prototype.id**: `importVideo3`
- **prototype label**: └ 영상 가져오기 (등록 후 수정)
- **app component**: `UploadV3` (ROUTES `app`)
- **web component**: `WebImportV3` (ROUTES `web`)
- **vue file**: `frontend/src/features/me/pages/videos/VideoEditHubPage.vue`
- **route**: `/me/videos/:id/edit` (name `me-video-edit`, 보호) — 캡처 웹 URL(`/me/videos/abc123/edit`) 정합 · [myVideoDetail](#myvideodetail) `✎ 수정`에서도 진입
- **transitions**:
  - → [importEditNutrition](#importeditnutrition) · [importEditIng](#importediting) · [importEditStep](#importeditstep) — 섹션 행 탭 → 풀스크린 편집(**앱**); 웹은 인라인 편집(전이 없음)
  - → [myVideos](#myvideos) — "저장"(= 저장 + 게시) → 내 영상 목록
  - (프로토타입 ROUTES `to`: `importEditNutrition` · `importEditIng` · `importEditStep` · `myVideos`)
- **behavior**: **구현 완료(#23).** 프로토타입 — 등록 완료 후 메타/콘텐츠 검토·수정 허브. "✓ 등록 완료" 영상 미리보기 + 제목 + 소스(YouTube URL, 읽기) + 태그(#한식 ✕ / #고단백 ✕ / #15분요리 ✕ / ＋추가) + `✨ AI 추출` 안내 + 섹션 행(칼로리 및 영양성분 480 kcal·탄단지+ › / 재료 6개 › / 조리 단계 4개 ›). **앱은 섹션 행 탭 → 풀스크린 편집**(importEdit*), **웹은 우측 패널 인라인 편집**. `getRecipeDetail`로 review 레시피 로드(OWNER 조회 가능)·seq 가드. **"저장" = 저장 + 게시(확정)**: 변경분 영속(`PATCH /recipes/{id}`[제목/태그]·`PATCH …/nutrition`·`PUT …/ingredients`·`PUT …/steps`) + **`POST /recipes/{id}/publish`(review→live)** → 피드 공개. 전부 `RecipeController` **실 BE**(publish 포함, ujk merge).
- **QA TODO**:
  - **반영=실동작** — FE☑(`VideoEditHubPage`) · BE☑(메타/영양/재료/단계 PATCH·PUT + `publish`, `RecipeController`). dev=MSW.
  - **저장=게시 확정(사용자 결정 2026-06-22)**: review 상태는 비공개라 "저장"이 publish까지 수행해 공개. 되돌리기 어려워 확인 시트("저장 후 공개") 1회. dev=MSW publish(비-review→409).
  - **저장 비원자성(알려진 한계, adversarial-review 반영)**: 단일 트랜잭션 엔드포인트 부재 → 편집(PATCH/PUT) 순차 후 publish. 성공한 섹션 dirty 즉시 해제 → 부분 실패 시 재시도가 남은 것만 이어 전송(review=비공개라 중간 실패는 "아직 비공개"). 완전 원자성은 BE 트랜잭션 엔드포인트 필요(후속).
- **구조 요약** (추출 `docs/prototype/structure/importVideo3.json` · 캡처 `captures/importVideo3-{app,web}.png`):
  - **app 아웃라인**: "← 영상 수정" + "저장" → 영상 미리보기("✓ 등록 완료") → 제목(닭가슴살 데리야끼 덮밥) → 소스(YouTube · `https://youtu.be/abc…`, 읽기) → 태그(#한식 ✕ / #고단백 ✕ / #15분요리 ✕ / ＋ 추가) → `✨ AI 추출 · 탭하여 수정` → 섹션 행(칼로리 및 영양성분 480 kcal·탄단지+ › / 재료 6개 › / 조리 단계 4개 ›) → 영상 삭제.
  - **web 아웃라인**: 크롬 → 공통 헤더 → 2단(좌: 영상 + 미리보기 / 우: 편집 폼 — 영양 표 + 재료 리스트(순서 변경) + 단계 리스트, **인라인**).
  - **인터랙티브(tap)**: app 6 — 뒤로 / 저장 / 영양 행 / 재료 행 / 단계 행 / 삭제. web — 글로벌 nav + 인라인 편집 다수.
- **구현 매핑**:
  - **가져갈 영역**: 제목·소스·태그 편집 + 3 섹션 행(앱 풀스크린 push) / 우측 패널 인라인 편집(웹) + 저장.
  - **frontend 경로**: 빌드 시 신설 · `PATCH /recipes/{id}`·`/nutrition` · `PUT /recipes/{id}/ingredients`·`/steps`(실재) 의존 · `publish`(신규 BE).
  - **프로토타입 대비 델타**:
    - [LAYOUT] **앱 풀스크린 push ↔ 웹 인라인 편집** 분기 — 웹은 `NutritionEditor`/`IngredientsEditor`/`StepsEditor` 공용 컴포넌트를 우측 패널에 인라인. 앱 섹션행은 풀스크린 라우트로 push.
    - [FUNCTIONAL] 앱: 섹션 행 진입 전 메타 dirty면 `PATCH /recipes/{id}` 먼저 영속(허브 언마운트→복귀 시 재조회로 보존). 서버=단일 SoT(클라 draft store 없음).
    - [FUNCTIONAL] **영상 삭제는 상세(myVideoDetail)에 위치** — 수정 허브에는 미포함(중복 제거).

---

### importEditNutrition — 칼로리·영양성분 편집 (풀스크린) 📱

- **prototype.id**: `importEditNutrition`
- **prototype label**: └└ 칼로리·영양성분 편집 (풀스크린)
- **app component**: `UploadV3CalEdit` (ROUTES `app`)
- **web component**: _(앱 전용)_ — ROUTES `web: null` (웹은 [importVideo3](#importvideo3) 우측 패널 인라인으로 흡수)
- **vue file**: `frontend/src/features/me/pages/videos/VideoEditNutritionPage.vue` (+ `me/components/videos/NutritionEditor.vue` 공용)
- **route**: `/me/videos/:id/edit/nutrition` (name `me-video-edit-nutrition`, 보호) — [importVideo3](#importvideo3) "칼로리 및 영양성분" 행에서 풀스크린 push
- **transitions**:
  - → [importVideo3](#importvideo3) — "저장"(PATCH 후 back)/`←` 뒤로(미저장) → 수정 허브
  - (프로토타입 ROUTES `to`: `importVideo3`)
- **behavior**: **구현 완료(#23).** 프로토타입 — 앱 전용 풀스크린 편집. "← 칼로리 수정" + 저장 + "1인분 기준 · 필드를 탭해 직접 수정" + 편집 필드(칼로리 480 kcal / 탄수화물 52 g / 단백질 32 g / 지방 14 g) + "✨ 1일 권장량 대비 %는 자동 재계산돼요". 영양 편집 BE(`PATCH /recipes/{id}/nutrition`, `RecipeController`) **실재**; dev=MSW.
- **QA TODO**:
  - **반영=실동작** — FE☑(`VideoEditNutritionPage`+`NutritionEditor`) · BE☑(`PATCH /recipes/{id}/nutrition`). 숫자 입력·빈칸=null. 저장=헤더 teleport(앱)/하단 버튼(웹 폴백)→back. %는 상세 영양 탭 RDA로 표시(미량성분 편집은 범위 외).
- **구조 요약** (추출 `docs/prototype/structure/importEditNutrition.json` · 캡처 `captures/importEditNutrition-app.png`):
  - **app 아웃라인**: 상태바 → "‹ 칼로리 수정" + "저장" → "1인분 기준 · 필드를 탭해 직접 수정" → 편집 필드(칼로리 480 kcal / 탄수화물 52 g / 단백질 32 g / 지방 14 g) → "✨ 1일 권장량 대비 %는 자동 재계산돼요".
  - **web 아웃라인**: 없음(앱 전용) — 웹은 `importVideo3` 우측 영양 표 인라인 편집.
  - **인터랙티브(tap)**: app 2 — 뒤로 / 저장. (와이어프레임이라 입력 필드는 표시용 `div`.)
- **구현 매핑**:
  - **가져갈 영역**: 영양 표 인라인 편집(칼로리/탄/단/지) + 저장.
  - **frontend 경로**: 빌드 시 신설(예: `features/videos/pages/ImportEditNutritionPage.vue`) · `PATCH /recipes/{id}/nutrition`(실재) 의존.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] `NutritionEditor` 컴포넌트는 앱 풀스크린·웹 수정 허브 인라인에서 공용.
    - [LAYOUT] **앱 전용 풀스크린** — 웹은 별도 화면 없이 수정 허브 인라인.

---

### importEditIng — 재료 편집 (풀스크린) 📱

- **prototype.id**: `importEditIng`
- **prototype label**: └└ 재료 편집 (풀스크린)
- **app component**: `UploadV3IngEdit` (ROUTES `app`)
- **web component**: _(앱 전용)_ — ROUTES `web: null` (웹은 [importVideo3](#importvideo3) 우측 패널 인라인으로 흡수)
- **vue file**: `frontend/src/features/me/pages/videos/VideoEditIngredientsPage.vue` (+ `me/components/videos/IngredientsEditor.vue` 공용)
- **route**: `/me/videos/:id/edit/ingredients` (name `me-video-edit-ingredients`, 보호) — [importVideo3](#importvideo3) "재료" 행에서 풀스크린 push
- **transitions**:
  - → [importVideo3](#importvideo3) — "저장"(PUT 후 back)/`←` 뒤로(미저장) → 수정 허브
  - (프로토타입 ROUTES `to`: `importVideo3`)
- **behavior**: **구현 완료(#23).** 프로토타입 — 앱 전용 풀스크린 편집. "← 재료 수정" + 저장 + "끌어서 순서 변경 · 수량 필드 탭해 수정" + 재료 리스트(6개: ☰ 드래그 핸들 · 이름 · 수량 · ✕ 삭제) + "＋ 재료 추가". 재료 일괄 교체 BE(`PUT /recipes/{id}/ingredients`, 배열 순서로 `order_idx` 자동 부여, `RecipeController`) **실재**; dev=MSW.
- **QA TODO**:
  - **반영=실동작** — FE☑(`VideoEditIngredientsPage`+`IngredientsEditor`) · BE☑(`PUT /recipes/{id}/ingredients`, 일괄 교체·order_idx 자동). 빈 이름 행은 페이로드 제외(@NotBlank).
- **구조 요약** (추출 `docs/prototype/structure/importEditIng.json` · 캡처 `captures/importEditIng-app.png`):
  - **app 아웃라인**: "‹ 재료 수정" + "저장" → "끌어서 순서 변경 · 수량 필드 탭해 수정" → 재료 리스트(☰ · 이름 · 수량 · ✕, 6행) → "＋ 재료 추가".
  - **web 아웃라인**: 없음(앱 전용) — 웹은 `importVideo3` 우측 재료 리스트 인라인 편집.
  - **인터랙티브(tap)**: app 2 — 뒤로 / 저장. (드래그·수량은 표시용 `div`.)
- **구현 매핑**:
  - **가져갈 영역**: 드래그 정렬 재료 리스트(이름·수량) + 행 추가/삭제 + 저장.
  - **frontend 경로**: 빌드 시 신설(예: `features/videos/pages/ImportEditIngredientsPage.vue`) · `PUT /recipes/{id}/ingredients`(실재) 의존.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **수량 = 단일 자유 텍스트 1칸(사용자 결정 2026-06-22)** — 저장 시 `parseQuantity`로 선행 숫자(정수·소수·`a/b` 분수·혼합분수 `1 1/2`→1.5)→`amount`·나머지→`unit` 분리. "약간" 등 무수량은 `amount=null`. 표시 역변환은 상세 `amountText` 규약 일치(혼합분수 오분해는 adversarial-review 반영 수정).
    - [FUNCTIONAL] **순서 변경 = DnD 주 + ↑↓ 보조(사용자 결정)** — 공용 `useSortable`(`shared/composables`, `move(from,to)` 프리미티브, 포인터 DnD + ↑↓, reduced-motion 존중). `IngredientsEditor`는 앱 풀스크린·웹 인라인 공용.
    - [LAYOUT] **앱 전용 풀스크린** — 웹은 수정 허브 인라인.

---

### importEditStep — 조리단계 편집 (풀스크린) 📱

- **prototype.id**: `importEditStep`
- **prototype label**: └└ 조리단계 편집 (풀스크린)
- **app component**: `UploadV3StepEdit` (ROUTES `app`)
- **web component**: _(앱 전용)_ — ROUTES `web: null` (웹은 [importVideo3](#importvideo3) 우측 패널 인라인으로 흡수)
- **vue file**: `frontend/src/features/me/pages/videos/VideoEditStepsPage.vue` (+ `me/components/videos/StepsEditor.vue` 공용)
- **route**: `/me/videos/:id/edit/steps` (name `me-video-edit-steps`, 보호) — [importVideo3](#importvideo3) "조리 단계" 행에서 풀스크린 push
- **transitions**:
  - → [importVideo3](#importvideo3) — "저장"(PUT 후 back)/`←` 뒤로(미저장) → 수정 허브
  - (프로토타입 ROUTES `to`: `importVideo3`)
- **behavior**: **구현 완료(#23).** 프로토타입 — 앱 전용 풀스크린 편집. "← 조리 단계 수정" + 저장 + "끌어서 순서 변경 · 텍스트 탭해 수정" + 단계 리스트(4개: ☰ 단계번호 · 설명 텍스트 · ✕ 삭제) + "＋ 조리 단계 추가". 단계 일괄 교체 BE(`PUT /recipes/{id}/steps`, 배열 순서로 `order_idx` 자동 부여, `RecipeController`) **실재**; dev=MSW.
- **QA TODO**:
  - **반영=실동작** — FE☑(`VideoEditStepsPage`+`StepsEditor`) · BE☑(`PUT /recipes/{id}/steps`, 일괄 교체·order_idx 자동). 빈 텍스트 행은 페이로드 제외(@NotBlank).
- **구조 요약** (추출 `docs/prototype/structure/importEditStep.json` · 캡처 `captures/importEditStep-app.png`):
  - **app 아웃라인**: "‹ 조리 단계 수정" + "저장" → "끌어서 순서 변경 · 텍스트 탭해 수정" → 단계 리스트(☰ · 단계번호 · 설명 · ✕, 4행) → "＋ 조리 단계 추가".
  - **web 아웃라인**: 없음(앱 전용) — 웹은 `importVideo3` 우측 단계 리스트 인라인 편집.
  - **인터랙티브(tap)**: app 2 — 뒤로 / 저장. (드래그·텍스트는 표시용 `div`.)
- **구현 매핑**:
  - **가져갈 영역**: 드래그 정렬 단계 리스트(설명) + 행 추가/삭제 + 저장.
  - **frontend 경로**: 빌드 시 신설(예: `features/videos/pages/ImportEditStepsPage.vue`) · `PUT /recipes/{id}/steps`(실재) 의존.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] 순서 변경 = DnD 주 + ↑↓ 보조(공용 `useSortable`) · 단계 번호는 배열 순서로 자동(표시 전용) · `StepsEditor` 앱·웹 공용.
    - [LAYOUT] **앱 전용 풀스크린** — 웹은 수정 허브 인라인.

---

### storyLib — 스토리 라이브러리

- **prototype.id**: `storyLib`
- **prototype label**: 스토리 라이브러리
- **app component**: `StoryLibV1` (ROUTES `app`)
- **web component**: `WebV10` (ROUTES `web`)
- **vue file**: `frontend/src/features/story/pages/StoryLibraryPage.vue` ✅
- **route**: `/me/stories` (`name: story-library`) — 마이 허브([mypage](#mypage)) "스토리" 탭 라우트 연결됨
- **transitions**:
  - → [storyLibActions](#storylibactions) — (앱) 카드 long-press → 액션 메뉴(BottomSheet)
  - → [story](story.md#story) — "＋ 새로 만들기" / 카드 편집 → 스토리 제작
  - → [mypage](#mypage) — (계획) 뒤로/탭 → 마이 허브
  - (프로토타입 ROUTES `to`: `storyLibActions` · `story` · `mypage`)
- **behavior**: **구현 완료.** 프로토타입 — 9:16 스토리 카드 그리드(날짜 배지 + 큰 KCAL 숫자 + 날짜 라벨, 일부 차트 바) + "＋ 새로 만들기". **앱은 카드 long-press → 액션 메뉴**(공유·다운로드·삭제), **웹은 카드 hover → 메뉴**(공유·다운로드·삭제). 현 상태 — FE `StoryLibraryPage.vue` + 라우트(`/me/stories`) 구현 완료. BE 목록(`GET /me/stories`)·삭제(`DELETE /stories/{id}`) 실 배선. 마이 허브 "스토리" 탭 연결됨.
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=실동작** — FE☑(`StoryLibraryPage.vue` 구현) · BE☑(`GET /me/stories`·`DELETE /stories/{id}` 실재). 마이 허브 "스토리" 탭 연결됨.
- **구조 요약** (추출 `docs/prototype/structure/storyLib.json` · 캡처 `captures/storyLib-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "마이 `⚙`" → 프로필(냠냠러 · 🔥 32일 연속) + "＋ 새로 만들기" → 가로 탭(통계/내 사진/저장/내 영상/**스토리**(활성)) → 9:16 카드 그리드(3열, 날짜 배지 `5/17` · 큰 "1,420 KCAL" · 날짜 라벨 `2026.5.17`, 일부 차트 바 `9,940`) → TabBar.
  - **web 아웃라인**: 크롬(`🔒 …/me/stories`) → 공통 헤더 → 좌측 사이드바(**스토리 24**(활성)) → 브레드크럼(`마이 › 스토리`) → "생성한 스토리 이미지" + "총 24개 · 최근 생성순 · 카드에 마우스를 올리면 메뉴(공유·다운로드·삭제)" + "＋ 새로 만들기" → 9:16 카드 그리드(4열, `NEW` 배지 · KCAL · `NYAMNYAM` 워터마크).
  - **인터랙티브(tap)**: app 21 — `⚙` / 새로 만들기 / 탭 5 / 카드 다수 / TabBar 4. web 41 — 글로벌 nav / 사이드바 / 새로 만들기 / 카드 hover 메뉴 다수.
- **구현 매핑**:
  - **가져갈 영역**: 9:16 스토리 카드 그리드 + "＋ 새로 만들기" CTA + 카드 액션(공유/다운로드/삭제) 진입.
  - **frontend 경로**: 빌드 시 신설(예: `features/story/pages/StoryLibraryPage.vue`) · `GET /me/stories`(목록, 실재) · `DELETE /stories/{id}`(삭제, 실재) 의존.
  - **프로토타입 대비 델타**:
    - [VISUAL] **스토리 카드 9:16 비율·날짜 배지·KCAL 숫자 표기** — 캡처 기준 그리드 레이아웃 정합 필요(이슈 #45 추적).
    - [LAYOUT] **앱 long-press ↔ 웹 hover** 액션 진입 차이.

---

### storyLibActions — 스토리 꾹 누름 (액션 메뉴) 📱

- **prototype.id**: `storyLibActions`
- **prototype label**: └ 스토리 꾹 누름 (액션 메뉴)
- **app component**: `StoryLibV2` (ROUTES `app`)
- **web component**: _(앱 전용)_ — ROUTES `web: null` (웹은 [storyLib](#storylib) 카드 hover 메뉴로 흡수)
- **vue file**: `frontend/src/features/story/pages/StoryLibraryActionsPage.vue` ✅
- **route**: BottomSheet 오버레이(`name: story-library-actions` 별도 라우트) — [storyLib](#storylib) 내 long-press 선택 상태로 구현, `foodAdd`·`capture3` 선례 동형
- **transitions**:
  - → [shareSheet](#sharesheet) — "공유" → 공유 시트
  - → [story](story.md#story) — "수정" → 스토리 제작(편집)
  - → [storyLib](#storylib) — "삭제"(`DELETE /stories/{id}`) 후 / "취소" → 보관함 복귀
  - (프로토타입 ROUTES `to`: `shareSheet` · `story` · `storyLib`)
- **behavior**: **구현 완료.** 프로토타입 — 앱 전용. storyLib 카드 long-press → 액션 메뉴(공유 / 다운로드 / 삭제[적색]) 팝오버(헤더 "꾹 눌러 액션 시트 ↓"). 현 상태 — FE `StoryLibraryActionsPage.vue` 구현 완료. 삭제 BE(`DELETE /stories/{id}`) 실 배선, 공유는 [shareSheet](#sharesheet) 위임. storyLib 내 BottomSheet 선택 상태로 구현.
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=실동작** — FE☑(`StoryLibraryActionsPage.vue` 구현) · BE☑(`DELETE /stories/{id}` 실재).
- **구조 요약** (추출 `docs/prototype/structure/storyLibActions.json` · 캡처 `captures/storyLibActions-app.png`):
  - **app 아웃라인**: storyLib 그리드(헤더 "내 스토리 · 꾹 눌러 액션 시트 ↓") 위에 선택 카드 강조 + 액션 팝오버(공유 / 다운로드 / 삭제[적색]).
  - **web 아웃라인**: 없음(앱 전용) — 웹은 storyLib 카드 hover 메뉴로 동일 기능 제공.
  - **인터랙티브(tap)**: app 14 — 카드 선택 / 공유 · 다운로드 · 삭제 / 배경(취소) 등.
- **구현 매핑**:
  - **가져갈 영역**: long-press 액션 시트(공유 / 다운로드 / 삭제) — storyLib 내 오버레이.
  - **frontend 경로**: 빌드 시 storyLib 페이지에 BottomSheet/팝오버(공유는 `shareSheet` 공용 오버레이로) · `DELETE /stories/{id}`(실재) 의존.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **공유/다운로드 액션** — 공유는 [shareSheet](#sharesheet) 위임, 다운로드(이미지 저장) 미구현(후속).
    - [LAYOUT] **storyLib 내 BottomSheet 오버레이** — `foodAdd`·`capture3` 선례 동형. 앱 전용(웹은 storyLib 카드 hover 메뉴).

---

### shareSheet — 공유 선택 (카톡/인스타)

- **prototype.id**: `shareSheet`
- **prototype label**: └ 공유 선택 (카톡/인스타)
- **app component**: `ShareSheetV1` (ROUTES `app`)
- **web component**: `ShareSheetWebV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/story/pages/StoryLibrarySharePage.vue` ✅ (StoryShareSurface 재사용)
- **route**: 오버레이(`name: story-library-share` 별도 라우트) — 공유 오버레이(앱 BottomSheet / 웹 중앙 모달), StoryShareSurface 재사용, [storyLibActions](#storylibactions)·[storyDone](story.md#storydone)에서 트리거
- **transitions**:
  - → [storyLib](#storylib) — 공유 완료/"닫기" → 보관함 복귀
  - (프로토타입 ROUTES `to`: `storyLib`)
- **behavior**: **구현 완료.** 프로토타입 — 공유 채널 선택. **앱은 BottomSheet** "어디로 공유할까요?"(스토리 메타 `2026.5.15 · 1,420 KCAL` + 인스타 스토리로 바로 공유 / 카카오톡으로 공유). **웹은 중앙 모달**(썸네일 + `2026.5.15 · 하루 요약` + `720×1280 · 단일 템플릿` + 인스타그램[이미지 다운로드 후 업로드] / 카카오톡 + "닫기"). 현 상태 — FE `StoryLibrarySharePage.vue` + `StoryShareSurface` 컴포넌트 구현 완료. 전용 BE 불요(Web Share API + 폴백 모달). [storyLibActions](#storylibactions)·[storyDone](story.md#storydone)에서 트리거.
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=실동작** — FE☑(`StoryLibrarySharePage.vue` + `StoryShareSurface` 구현) · BE 불요(`—`, Web Share API). 카톡/인스타 SDK 연동·이미지 다운로드 폴백은 후속.
- **구조 요약** (추출 `docs/prototype/structure/shareSheet.json` · 캡처 `captures/shareSheet-{app,web}.png`):
  - **app 아웃라인**: storyLib 딤 처리 위 BottomSheet "어디로 공유할까요?" + 스토리 메타(`2026.5.15 · 1,420 KCAL`) + "인스타 스토리로 바로 공유"(인스타그램 앱 자동 열림) / "카카오톡으로 공유"(친구·채팅방 전송).
  - **web 아웃라인**: storyLib 딤 처리 위 중앙 모달 — 썸네일 + "`2026.5.15 · 하루 요약`" + "`720×1280 · 단일 템플릿`" + "어디로 공유할까요?" → 인스타그램(이미지 다운로드 후 업로드) / 카카오톡으로 공유 + "닫기".
  - **인터랙티브(tap)**: app 0~ — 인스타 / 카카오 / 배경(닫기) (와이어프레임 시맨틱 미검출). web 1~ — 인스타 / 카카오 / 닫기.
- **구현 매핑**:
  - **가져갈 영역**: 공유 채널 시트(인스타 / 카카오 / 링크 복사) + 스토리 미리보기 메타(날짜·KCAL·해상도).
  - **frontend 경로**: 빌드 시 공유 오버레이 컴포넌트(`storyLib`·`story` 공용) · Web Share API(`navigator.share`) + 폴백 모달 · BE 불요.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **카카오·인스타 SDK 연동** — `navigator.share` + Web Share API 폴백 구현됐으나 카톡/인스타 네이티브 SDK 연동 미구현(후속).
    - [LAYOUT] **앱 OS Share Sheet/BottomSheet ↔ 웹 Web Share API + 폴백 모달** — 공유 오버레이 모달.

---

## 보존 목록 — IMPROVE 역행 금지

> 아래 항목은 **보안·비즈니스 결정·adversarial-review 반영**으로 F5 캡처 대비 의도적으로 다르게 구현된 것이다. 정합 작업(#41~#44)에서 **캡처로 되돌리거나 삭제하지 말 것**. 권위 출처 = 에픽 #41 본문.

| # | 화면 | 설명 | 근거 | 위치 |
|---|------|------|------|------|
| ③ | `setPassword` | **현재 비번 불일치 422-not-401** — 전역 401 인터셉터가 refresh→logout을 트리거하므로 단순 오타가 강제 로그아웃 유발을 방지 | 전역 인터셉터 방어 [[protected-endpoint-401-interceptor]] | `behavior` 산문(422 code=INVALID_PASSWORD 분기 설명) |
| ④ | `setAccount` | **닉네임 + 아바타만 편집** — 아이디·이메일(읽기)·휴대폰·생년월일·성별 필드 미구현(이메일은 미영속이라 의도적 제외) | GET /me 위조회피 · 미영속 필드 노출 차단 | 델타 불릿 `[IMPROVE]` 표시됨 |
| ⑤ | `importVideo2` | **param 재사용 가드** — `numericId` watch(immediate)로 id 변경마다 reset+resume, 완료 이동은 완료된 `job.id` 기준 | adversarial-review 반영 · 이전 job 완료가 새 id 화면으로 누수 방지 | 델타 불릿 `[IMPROVE]` 표시됨 |
| ⑨ | `importVideo3` | **저장=게시 확정** + **저장 비원자성 알려진 한계** — "저장"이 publish까지 수행해 공개 + 단일 트랜잭션 부재 시 재시도 설계 | 사용자 결정 2026-06-22 · adversarial-review 반영 | QA TODO 산문(건드리지 않음) |
