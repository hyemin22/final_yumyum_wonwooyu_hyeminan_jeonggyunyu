# 페이지 명세 — 마이

기반 프로토타입: `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html`

## 프로토타입 진입 방법

1. `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).

## 카테고리 공통 규약

- **영상 가져오기 ASYNC 패턴**: `POST /videos/import` → `{ id, status }` 즉시 반환. 클라가 `.../status` 폴링(1.5~2초). 세부 진행 단계(download/transcript/…)는 캐시 휘발성 표시.
- **저장 레시피**: `saved_recipes` 테이블. 토글 방식.

---

### mypage — 월간 통계

- **prototype.id**: `mypage`
- **prototype label**: 월간 통계
- **app component**: `MyV1`
- **web component**: `WebV4`
- **vue file**: `frontend/src/features/me/pages/MyHubPage.vue` ✅ (허브 셸)
- **route**: `/me`
- **behavior**:
  - **현재 구현**: 허브 셸 + 진입 동선만(프로필 헤더·서브 네비). 월간 통계는 "준비중" placeholder. 저장은 `/me/saved` 연결, 나머지 서브탭은 _planned_.
  - 월 캘린더·월 합계·기록일 기준 일평균·6개월 추이는 `GET /summaries/monthly?year=&month=` 사용
  - 자주 먹은 음식은 `GET /stats/top-foods?year=&month=` 사용
  - 식사 시간은 `GET /stats/meal-times?year=&month=` 사용
  - 연월 변경 시 세 API에 선택한 동일 `year`, `month`를 전달해 다시 조회
  - 통계가 없는 날짜와 월도 0으로 표시하며 `balance_score=null`은 점수 미산정 상태로 표시
  - 식사 시간의 `average_time=null`, `meal_count=0`은 기록 없음 상태로 표시
  - AI 코치는 이번 MVP 범위에서 제외
- **QA TODO**: (페이지 PR 에서 채움)

---

### settings — 설정

- **prototype.id**: `settings`
- **prototype label**: └ 설정
- **app component**: `SettingsV1`
- **web component**: `WebSettingsV1`
- **vue file**: `frontend/src/features/me/pages/SettingsHubPage.vue` ✅
- **route**: `/me/settings`
- **behavior**: 섹션형 리스트. 각 행 탭 → 서브 페이지. 로그아웃 행은 마지막.
- **QA TODO**: (페이지 PR 에서 채움)

---

### setAccount — 설정 · 프로필 편집

- **prototype.id**: `setAccount`
- **prototype label**: └└ 설정 · 프로필 편집
- **app component**: `SettingsAccountV1`
- **web component**: `WebSettingsAccount`
- **vue file**: `frontend/src/features/me/pages/AccountSettingsPage.vue` ✅
- **route**: `/me/settings/account`
- **behavior**: 닉네임·아바타·이메일(읽기). 저장 시 PATCH `/me`.
- **QA TODO**: (페이지 PR 에서 채움)

---

### setPassword — 설정 · 비밀번호 변경

- **prototype.id**: `setPassword`
- **prototype label**: └└ 설정 · 비밀번호 변경
- **app component**: `SettingsPasswordV1`
- **web component**: `WebSettingsPassword`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 현재/새/확인. 정책 검사. POST `/me/password`.
- **QA TODO**: (페이지 PR 에서 채움)

---

### setLinked — 설정 · 연결된 계정

- **prototype.id**: `setLinked`
- **prototype label**: └└ 설정 · 연결된 계정
- **app component**: `SettingsLinkedV1`
- **web component**: `WebSettingsLinked`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 카카오·이메일 IDP 토글(USER 1:N AUTH_IDENTITY). 연결 해제는 1개 남기면 차단.
- **QA TODO**: (페이지 PR 에서 채움)

---

### setGoal — 설정 · 목표 다시 설정

- **prototype.id**: `setGoal`
- **prototype label**: └└ 설정 · 목표 다시 설정
- **app component**: `SettingsGoalV1`
- **web component**: `WebSettingsGoal`
- **vue file**: `frontend/src/features/me/pages/GoalSettingsPage.vue` ✅
- **route**: `/me/settings/goal`
- **behavior**: Onboard3 와 동일 슬라이더. 저장 즉시 홈/통계에 반영.
- **QA TODO**: (페이지 PR 에서 채움)

---

### setExport — 설정 · 데이터 내보내기

- **prototype.id**: `setExport`
- **prototype label**: └└ 설정 · 데이터 내보내기
- **app component**: `SettingsExportV1`
- **web component**: `WebSettingsExport`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 기간 선택 → POST 비동기 작업, 완료 시 다운로드 알림.
- **QA TODO**: (페이지 PR 에서 채움)

---

### setTerms — 설정 · 이용약관

- **prototype.id**: `setTerms`
- **prototype label**: └└ 설정 · 이용약관
- **app component**: `SettingsTermsV1`
- **web component**: `WebSettingsTerms`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 정적 문서. 스크롤.
- **QA TODO**: (페이지 PR 에서 채움)

---

### setPrivacy — 설정 · 개인정보 처리방침

- **prototype.id**: `setPrivacy`
- **prototype label**: └└ 설정 · 개인정보 처리방침
- **app component**: `SettingsPrivacyV1`
- **web component**: `WebSettingsPrivacy`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 정적 문서. 스크롤.
- **QA TODO**: (페이지 PR 에서 채움)

---

### photos — 내 사진

- **prototype.id**: `photos`
- **prototype label**: 내 사진
- **app component**: `PhotosV1`
- **web component**: `WebV9`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 사진 그리드. 탭 → 끼니 상세.
- **QA TODO**: (페이지 PR 에서 채움)

---

### saved — 저장한 레시피

- **prototype.id**: `saved`
- **prototype label**: 저장한 레시피
- **app component**: `SavedV1`
- **web component**: `WebV8`
- **vue file**: `frontend/src/features/me/pages/SavedRecipesPage.vue` ✅
- **route**: `/me/saved`
- **transitions**:
  - → [detail](main.md#detail) — 카드 탭
  - → [feed](main.md#feed) — 빈 상태 "레시피 탐색" CTA
- **behavior**: 저장 목록(GET `/me/saved`, 피드와 동일한 카드 그리드 `grid-cols-2 → md:3 → lg:4`). 정렬 3종 — 최근 저장순(`recent`, 기본)/저장 많은 순(`popular`)/조리시간 짧은 순(`shortest`). **정렬 상태는 라우트 query `?sort=`가 단일 진실 소스**(기본값 recent는 생략, feed의 B2-3 가이드 동일) → 뒤로가기·새로고침 복원. cursor 무한 스크롤(`useRecipeList` 재사용). 빈 상태 → "레시피 탐색" CTA(`/feed`). 필터는 미지원(백엔드 스펙 §14 — 정렬만).
- **QA TODO**:
  - 목록 로딩/빈/에러 상태 ✅ — `aria-live="polite"` 영역, 에러 시 "다시 시도", 빈 목록 시 "레시피 탐색" CTA
  - 무한 스크롤 ✅ — IntersectionObserver 센티널 + next_cursor (`useRecipeList`의 single-flight·stale 응답 폐기 가드 동일)
  - 상세에서 저장 해제 → back 복귀 시 목록 갱신 — KeepAlive 없음 → 재마운트 시 1페이지부터 재조회로 충족(별도 동기화 코드 없음)
  - ✅ 앱 내 진입 동선 — 마이 허브(`/me`)의 저장 탭 + 모바일 TabBar 마이 탭으로 진입(#5). 직접 URL 의존 제거

---

### myVideos — 내 영상

- **prototype.id**: `myVideos`
- **prototype label**: 내 영상
- **app component**: `MyVideosV1`
- **web component**: `WebMyVideosV1`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 내가 가져온 영상 카드. ＋ 가져오기 CTA.
- **QA TODO**: (페이지 PR 에서 채움)

---

### myVideoDetail — 내 영상 상세 (레시피)

- **prototype.id**: `myVideoDetail`
- **prototype label**: └ 내 영상 상세 (레시피)
- **app component**: `MyVideoDetailV1`
- **web component**: `MyVideoDetailWebV1`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 영상 + 탭 3종. 수정 진입은 ✎ 버튼.
- **QA TODO**: (페이지 PR 에서 채움)

---

### myVideoDetailChapter — 내 영상 · 따라 만들기

- **prototype.id**: `myVideoDetailChapter`
- **prototype label**: └└ 내 영상 · 따라 만들기
- **app component**: `MyVideoDetailChapterV1`
- **web component**: `MyVideoDetailWebChapter`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 챕터 + seek.
- **QA TODO**: (페이지 PR 에서 채움)

---

### myVideoDetailNutrition — 내 영상 · 영양

- **prototype.id**: `myVideoDetailNutrition`
- **prototype label**: └└ 내 영상 · 영양
- **app component**: `MyVideoDetailNutritionV1`
- **web component**: `MyVideoDetailWebNutrition`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: grams 재계산.
- **QA TODO**: (페이지 PR 에서 채움)

---

### importVideo — 영상 가져오기 (링크 입력)

- **prototype.id**: `importVideo`
- **prototype label**: └ 영상 가져오기 (링크 입력)
- **app component**: `UploadV1`
- **web component**: `WebImportV1`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: YouTube/IG URL Input + 가져오기 CTA. POST `/videos/import` → `{id, status}` 반환.
- **QA TODO**: (페이지 PR 에서 채움)

---

### importVideo2 — 영상 가져오기 (진행 중)

- **prototype.id**: `importVideo2`
- **prototype label**: └ 영상 가져오기 (진행 중)
- **app component**: `UploadV2`
- **web component**: `WebImportV2`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 폴링(1.5~2초). 진행 단계(download/transcript/…) 캐시 기반 휘발성 표시. 완료 시 수정으로.
- **QA TODO**: (페이지 PR 에서 채움)

---

### importVideo3 — 영상 가져오기 (등록 후 수정)

- **prototype.id**: `importVideo3`
- **prototype label**: └ 영상 가져오기 (등록 후 수정)
- **app component**: `UploadV3`
- **web component**: `WebImportV3`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 칼로리·재료·조리단계 섹션 카드. 행 탭 → 풀스크린 편집(앱). 웹은 인라인 편집.
- **QA TODO**: (페이지 PR 에서 채움)

---

### importEditNutrition — 칼로리·영양성분 편집 (풀스크린) 📱

- **prototype.id**: `importEditNutrition`
- **prototype label**: └└ 칼로리·영양성분 편집 (풀스크린)
- **app component**: `UploadV3CalEdit`
- **web component**: _(앱 전용)_
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 풀스크린 모달. 영양 표 편집 + 저장.
- **QA TODO**: (페이지 PR 에서 채움)

---

### importEditIng — 재료 편집 (풀스크린) 📱

- **prototype.id**: `importEditIng`
- **prototype label**: └└ 재료 편집 (풀스크린)
- **app component**: `UploadV3IngEdit`
- **web component**: _(앱 전용)_
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 행 추가/삭제 + 정렬.
- **QA TODO**: (페이지 PR 에서 채움)

---

### importEditStep — 조리단계 편집 (풀스크린) 📱

- **prototype.id**: `importEditStep`
- **prototype label**: └└ 조리단계 편집 (풀스크린)
- **app component**: `UploadV3StepEdit`
- **web component**: _(앱 전용)_
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 단계 추가/삭제 + 정렬.
- **QA TODO**: (페이지 PR 에서 채움)

---

### storyLib — 스토리 라이브러리

- **prototype.id**: `storyLib`
- **prototype label**: 스토리 라이브러리
- **app component**: `StoryLibV1`
- **web component**: `WebV10`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 9:16 카드 그리드. 앱은 long-press → 액션 메뉴.
- **QA TODO**: (페이지 PR 에서 채움)

---

### storyLibActions — 스토리 꾹 누름 (액션 메뉴) 📱

- **prototype.id**: `storyLibActions`
- **prototype label**: └ 스토리 꾹 누름 (액션 메뉴)
- **app component**: `StoryLibV2`
- **web component**: _(앱 전용)_
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: BottomSheet: 공유·수정·삭제·취소.
- **QA TODO**: (페이지 PR 에서 채움)

---

### shareSheet — 공유 선택 (카톡/인스타)

- **prototype.id**: `shareSheet`
- **prototype label**: └ 공유 선택 (카톡/인스타)
- **app component**: `ShareSheetV1`
- **web component**: `ShareSheetWebV1`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 카톡/인스타/링크 복사. OS Share Sheet 트리거(앱). 웹은 Web Share API + 폴백 모달.
- **QA TODO**: (페이지 PR 에서 채움)
