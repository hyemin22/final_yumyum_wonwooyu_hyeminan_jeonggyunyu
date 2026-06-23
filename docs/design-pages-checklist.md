# 프론트 페이지 구현 체크리스트

기반: `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` · 페이지별 상세는 `docs/design-pages-spec/` 참조.
프로토타입 화면 캡처(ground truth)·UI 정합성은 [`design-pages-spec/_prototype-realign.md`](design-pages-spec/_prototype-realign.md) 참조.

**범례**

- `[x]` = UI 구현 완료(데이터는 mock이어도 무방). 배선 상태는 별도 표기.
- `배선 ✅` = `shared/services/http` 경유 실 API 호출 코드로 전환됨(네트워크는 MSW 모킹 포함) · `배선 ☐` = 로컬 mock(setTimeout 등) 단계.
- **설계 권위** = F5 캡처(`captures/<id>-{app,web}.png`) — `[x]` 구현 상태와 무관. 정합 대상은 캡처(이슈 #41~#45). 역행 금지 9건은 각 그룹 스펙 `## 보존 목록` 참조.
- 페이지 PR 시 [_followup.md 우선순위 인덱스](design-pages-spec/_followup.md#우선순위-인덱스)에서 트리거 걸린 횡단 작업(http 배선·zod·폴링 등)을 확인한다.
- 작업 순서는 [flowchart.md](flowchart.md)의 흐름 단위로 묶어 진행(수직 슬라이스). 흐름의 마지막 페이지 PR에서 해당 spec QA TODO에 cross-page 항목(상태 전달·뒤로가기·실패 시 중단)을 채워 흐름 QA를 수행한다.

**진척: 51 / 51** (capture2 스킵 1 포함 · 2026-06-23 stale 정정)


---

## AUTH · 진입 (8 / 8)

- [x] [진입 시작 화면](design-pages-spec/auth.md#auth) — `auth/IntroPage.vue` · `/` (콜백 `auth/KakaoCallbackPage.vue` · `/auth/kakao/callback`) · 배선 ✅
- [x] [이메일 로그인](design-pages-spec/auth.md#authLogin) — `auth/EmailLoginPage.vue` · `/auth/login` · 배선 ✅
- [x] [└ 비밀번호 찾기 (이메일)](design-pages-spec/auth.md#authForgot1) — `auth/EmailForgotPage.vue` · `/auth/forgot` · 배선 ✅
- [x] [└ 비밀번호 재설정](design-pages-spec/auth.md#authForgot2) — `auth/EmailResetPage.vue` · `/auth/reset` · 배선 ✅
- [x] [이메일 가입 STEP1](design-pages-spec/auth.md#authSignup) — `auth/EmailSignupPage.vue` · `/auth/signup` · 배선 ✅
- [x] [개인정보 STEP1 (닉네임)](design-pages-spec/auth.md#onboard) — `onboard/OnboardEntryPage.vue` · `/onboard` (데스크톱 `OnboardWebPage.vue` 렌더 · 모바일 `onboard/app/ProfileStepPage.vue` · `/onboard/profile`로 redirect) · 배선 ✅
- [x] [└ 앱 STEP 2 (신체정보) 📱](design-pages-spec/auth.md#onboard2) — `onboard/app/BodyStepPage.vue` · `/onboard/body` · 배선 ✅
- [x] [└ 앱 STEP 3 (목표) 📱](design-pages-spec/auth.md#onboard3) — `onboard/app/GoalStepPage.vue` · `/onboard/goal` · 배선 ✅

## MAIN (9 / 9)

- [x] [홈 · 대시보드](design-pages-spec/main.md#home) — `home/HomePage.vue` · `/home` · 배선 부분 ✅ (끼니 타임라인·영양 도넛·목표 배선 완료 / 주간 추세·저녁 추천·최근 7일은 **백엔드 구현 완료**(`/summaries/weekly`·`/recommendations`·`/insights`)이나 FE 미배선=준비중 · [_followup C](design-pages-spec/_followup.md#c-백엔드-구현-완료--fe-배선-대기-실-be--mock-격차) 참조)
- [x] [└ FAB 탭 시 선택 시트 📱](design-pages-spec/main.md#fabPicker) — `layouts/AppLayout.vue` · BottomSheet · 배선 ✅ (끼니 기록 / 스토리 제작 모두 연결)
- [x] [레시피](design-pages-spec/main.md#feed) — `recipe/pages/FeedPage.vue` · `/feed` · 배선 ✅ · ⚠ 태그 필터는 백엔드 500 버그로 E2E 보류(spec QA 참조)
- [x] [└ 검색 (앱+웹)](design-pages-spec/main.md#feedSearch) — `recipe/pages/FeedSearchPage.vue` · `/feed/search` · 배선 ✅
- [x] [요리 추천](design-pages-spec/main.md#recommend) — `recommend/pages/RecommendPage.vue` · `/recommend` · 배선 ✅ (AI 영양 분석 배너·키워드·주간 영양 밸런스(웹)·필터/정렬·추천 그리드 / 실 BE `/recommendations`·`/recommendations/keywords` 연동 · sort 정렬·balance 필드는 백엔드 후속, MSW 선반영)
- [x] [영상/레시피 상세](design-pages-spec/main.md#detail) — `recipe/pages/RecipeDetailPage.vue` · `/recipes/:id` · 배선 ✅ (우하단 챗봇 FAB 포함)
- [x] [└ 따라 만들기 탭](design-pages-spec/main.md#detailChapter) — `recipe/pages/detail/DetailChapterTab.vue` · 상세 내 탭 · 배선 ✅
- [x] [└ 영양 탭](design-pages-spec/main.md#detailNutrition) — `recipe/pages/detail/DetailNutritionTab.vue` · 상세 내 탭 · 배선 ✅ (kcal·탄단지 표시만 — 스펙 드리프트 주석 참조)
- [x] [└ 츄츄츄 챗봇](design-pages-spec/main.md#chatbot) — `chatbot/pages/ChatbotPage.vue` · `/recipes/:id/chat` · 배선 ✅

## 기록 플로우 (6 / 6 · 스킵 1)

- [x] [STEP 1 식사+사진(1장)](design-pages-spec/capture.md#capture1) — `capture/CaptureStep1Page.vue` · `/capture` · 배선 ✅
- [x] [STEP 2 갤러리 (앱·1장) 📱](design-pages-spec/capture.md#capture2) — 스킵 확정(#25) · STEP1 file input 대체 · 별도 화면 없음
- [x] [STEP 3 하단 스낵바](design-pages-spec/capture.md#capture3) — `capture/components/GlobalAnalysisSnackbar.vue` · App.vue 전역 호스트 · 배선 ✅
- [x] [사진 분석 결과](design-pages-spec/capture.md#photoAnalysis) — `capture/pages/MealResultPage.vue` · `/meals/:id` · 배선 ✅
- [x] [└ 분석 결과 수정](design-pages-spec/capture.md#photoAnalysisEdit) — `capture/components/PhotoAnalysisEditV1.vue` · `/meals/:id` (편집 모드 토글) · 배선 ✅
- [x] [└└ 음식 추가 (검색)](design-pages-spec/capture.md#foodAdd) — `capture/components/FoodAddSheet.vue` · BottomSheet · 배선 ✅

## 마이 (24 / 24)

- [x] [월간 통계](design-pages-spec/my.md#mypage) — `me/pages/MyHubPage.vue` · `/me` · 배선 및 월간 통계 본구현 ✅ (`/summaries/monthly`·`/stats/top-foods`·`/stats/meal-times` 연동, 월 이동·빈 상태·vitest 완료 / 월간 통계 본구현은 FE 연동 완료. 단, AI 인사이트는 아직 실제 API미연동/백엔드는 구현완료)

- [x] [└ 설정](design-pages-spec/my.md#settings) — `me/pages/SettingsHubPage.vue` · `/me/settings` · 배선 ✅
- [x] [└└ 설정 · 프로필 편집](design-pages-spec/my.md#setAccount) — `me/pages/AccountSettingsPage.vue` · `/me/settings/account` · 배선 ✅
- [x] [└└ 설정 · 비밀번호 변경](design-pages-spec/my.md#setPassword) — `me/pages/PasswordSettingsPage.vue` · `/me/settings/password` · 배선 ✅ (MSW 모킹 · 실 BE `/auth/password/change`는 후속 #15, 422+code 계약)
- [x] [└└ 설정 · 연결된 계정](design-pages-spec/my.md#setLinked) — `me/pages/LinkedAccountsPage.vue` · `/me/settings/linked` · 배선 ☐ (정적 모킹 IDP 목록, BE 연결/해제 엔드포인트 부재)
- [x] [└└ 설정 · 목표 다시 설정](design-pages-spec/my.md#setGoal) — `me/pages/GoalSettingsPage.vue` · `/me/settings/goal` · 배선 ✅
- [x] [└└ 설정 · 데이터 내보내기](design-pages-spec/my.md#setExport) — `me/pages/ExportDataPage.vue` · `/me/settings/export` · 배선 ☐ (정적 모킹 선택 UI, BE export 엔드포인트 부재)
- [x] [└└ 설정 · 이용약관](design-pages-spec/my.md#setTerms) — `me/pages/TermsOfServicePage.vue` · `/me/settings/terms` · 배선 ✅ (정적 콘텐츠, BE 불요)
- [x] [└└ 설정 · 개인정보 처리방침](design-pages-spec/my.md#setPrivacy) — `me/pages/PrivacyPolicyPage.vue` · `/me/settings/privacy` · 배선 ✅ (정적 콘텐츠, BE 불요)
- [x] [내 사진](design-pages-spec/my.md#photos) — `me/pages/MyPhotosPage.vue` · `/me/photos` · 배선 ☐ (홈 끼니 API 우회, 전용 사진 엔드포인트 부재)
- [x] [저장한 레시피](design-pages-spec/my.md#saved) — `me/pages/SavedRecipesPage.vue` · `/me/saved` · 배선 ✅ (마이 허브(`/me`) 저장 탭·모바일 TabBar로 진입 동선 연결)
- [x] [내 영상](design-pages-spec/my.md#myVideos) — `me/pages/MyVideosPage.vue` · `/me/recipes` · 배선 ✅ (MSW 모킹 · 실 BE `GET /me/recipes` **구현됨**(live-only, API.md §8) — FE는 processing/review/failed status 노출이라 의미 갭(배선 시 정합) · 마이 허브 "내 영상" 탭 진입 · 가져오기 CTA 준비중)
- [x] [└ 내 영상 상세 (레시피)](design-pages-spec/my.md#myVideoDetail) — `recipe/pages/RecipeDetailPage.vue` 재사용 · `/recipes/:id` · 배선 ✅ (detail 재사용 + is_owner 소유자 액션: 🗑삭제 `DELETE /recipes/{id}` 실배선 · ✎수정 → `/me/videos/:id/edit` #23)
- [x] [└└ 내 영상 · 따라 만들기](design-pages-spec/my.md#myVideoDetailChapter) — `recipe/pages/detail/DetailChapterTab.vue` 재사용 · 상세 내 탭 · 배선 ✅
- [x] [└└ 내 영상 · 영양](design-pages-spec/my.md#myVideoDetailNutrition) — `recipe/pages/detail/DetailNutritionTab.vue` 재사용 · 상세 내 탭 · 배선 ✅
- [x] [└ 영상 가져오기 (링크 입력)](design-pages-spec/my.md#importVideo) — `me/pages/videos/ImportVideoPage.vue` · `/me/videos/import` · 배선 ✅ (`POST /my-recipes/import` 실 BE, dev=MSW · youtube 전용, 409 중복 가드 · #23)
- [x] [└ 영상 가져오기 (진행 중)](design-pages-spec/my.md#importVideo2) — `me/pages/videos/ImportProgressPage.vue` · `/me/videos/import/:id` · 배선 ✅ (`GET /my-recipes/{id}/status` 폴링 `useAsyncJob` 재사용 · review→수정 허브 · failed UI · #23)
- [x] [└ 영상 가져오기 (등록 후 수정)](design-pages-spec/my.md#importVideo3) — `me/pages/videos/VideoEditHubPage.vue` · `/me/videos/:id/edit` · 배선 ✅ (앱 섹션행→풀스크린/웹 인라인 · "저장"=메타·편집 영속 + `POST /recipes/{id}/publish`(review→live) · #23)
- [x] [└└ 칼로리·영양성분 편집 (풀스크린) 📱](design-pages-spec/my.md#importEditNutrition) — `me/pages/videos/VideoEditNutritionPage.vue`(+`NutritionEditor`) · `/me/videos/:id/edit/nutrition` · 배선 ✅ (`PATCH /recipes/{id}/nutrition` · #23)
- [x] [└└ 재료 편집 (풀스크린) 📱](design-pages-spec/my.md#importEditIng) — `me/pages/videos/VideoEditIngredientsPage.vue`(+`IngredientsEditor`) · `/me/videos/:id/edit/ingredients` · 배선 ✅ (`PUT /recipes/{id}/ingredients` · 수량 단일필드 파싱 · DnD+↑↓ · #23)
- [x] [└└ 조리단계 편집 (풀스크린) 📱](design-pages-spec/my.md#importEditStep) — `me/pages/videos/VideoEditStepsPage.vue`(+`StepsEditor`) · `/me/videos/:id/edit/steps` · 배선 ✅ (`PUT /recipes/{id}/steps` · DnD+↑↓ · #23)
- [x] [스토리 라이브러리](design-pages-spec/my.md#storyLib) — `story/pages/StoryLibraryPage.vue` · `/me/stories` · 배선 ✅
- [x] [└ 스토리 꾹 누름 (액션 메뉴) 📱](design-pages-spec/my.md#storyLibActions) — `story/pages/StoryLibraryActionsPage.vue` · BottomSheet · 배선 ✅
- [x] [└ 공유 선택 (카톡/인스타)](design-pages-spec/my.md#shareSheet) — `story/pages/StoryLibrarySharePage.vue` · `StoryShareSurface` 재사용 · 배선 ✅

## 스토리 (4 / 4)

- [x] [스토리 제작 (9:16)](design-pages-spec/story.md#story) — `story/pages/StoryEditorPage.vue` · `/stories/new` · 배선 ✅
- [x] [└ 공유 선택 팝업 (앱) 📱](design-pages-spec/story.md#storyShareSheet) — `story/components/StoryShareSurface.vue` · BottomSheet · 배선 ✅
- [x] [└ 앱 사진 선택 (최대3장) 📱](design-pages-spec/story.md#storyPick) — `story/pages/StoryPhotoPickerPage.vue` · `/stories/new/photos` · 배선 ✅
- [x] [└ 완성 스토리 확인 (저장됨)](design-pages-spec/story.md#storyDone) — `story/pages/StoryCompletePage.vue` · `/stories/:id/complete` · 배선 ✅
