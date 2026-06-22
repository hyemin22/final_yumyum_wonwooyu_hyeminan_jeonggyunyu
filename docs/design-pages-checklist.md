# ?�론???�이지 구현 체크리스??

기반: `docs/prototype/?�냠 ?�로?��???(F5 ?�자?? · standalone.html` · ?�이지�??�세??`docs/design-pages-spec/` 참조.
?�로?��????�면 캡처(ground truth)·UI ?�합?��? [`design-pages-spec/_prototype-realign.md`](design-pages-spec/_prototype-realign.md) 참조.

**범�?**

- `[x]` = UI 구현 ?�료(?�이?�는 mock?�어??무방). 배선 ?�태??별도 ?�기.
- `배선 ?? = `shared/services/http` 경유 ??API ?�출 코드�??�환???�트?�크??MSW 모킹 ?�함) · `배선 ?? = 로컬 mock(setTimeout ?? ?�계.
- ?�이지 PR ??[_followup.md ?�선?�위 ?�덱??(design-pages-spec/_followup.md#?�선?�위-?�덱???�서 ?�리�?걸린 ?�단 ?�업(http 배선·zod·?�링 ?????�인?�다.
- ?�업 ?�서??[flowchart.md](flowchart.md)???�름 ?�위�?묶어 진행(?�직 ?�라?�스). ?�름??마�?�??�이지 PR?�서 ?�당 spec QA TODO??cross-page ??��(?�태 ?�달·?�로가기·실????중단)??채워 ?�름 QA�??�행?�다.

**진척: 32 / 51**

---

## AUTH · 진입 (8 / 8)

- [x] [진입 ?�작 ?�면](design-pages-spec/auth.md#auth) ??`auth/IntroPage.vue` · `/` (콜백 `auth/KakaoCallbackPage.vue` · `/auth/kakao/callback`) · 배선 ??
- [x] [?�메??로그??(design-pages-spec/auth.md#authLogin) ??`auth/EmailLoginPage.vue` · `/auth/login` · 배선 ??
- [x] [??비�?번호 찾기 (?�메??](design-pages-spec/auth.md#authForgot1) ??`auth/EmailForgotPage.vue` · `/auth/forgot` · 배선 ??
- [x] [??비�?번호 ?�설??(design-pages-spec/auth.md#authForgot2) ??`auth/EmailResetPage.vue` · `/auth/reset` · 배선 ??
- [x] [?�메??가??STEP1](design-pages-spec/auth.md#authSignup) ??`auth/EmailSignupPage.vue` · `/auth/signup` · 배선 ??
- [x] [개인?�보 STEP1 (?�네??](design-pages-spec/auth.md#onboard) ??`onboard/OnboardEntryPage.vue` · `/onboard` (?�스?�톱 `OnboardWebPage.vue` ?�더 · 모바??`onboard/app/ProfileStepPage.vue` · `/onboard/profile`�?redirect) · 배선 ??
- [x] [????STEP 2 (?�체?�보) ?��](design-pages-spec/auth.md#onboard2) ??`onboard/app/BodyStepPage.vue` · `/onboard/body` · 배선 ??
- [x] [????STEP 3 (목표) ?��](design-pages-spec/auth.md#onboard3) ??`onboard/app/GoalStepPage.vue` · `/onboard/goal` · 배선 ??

## MAIN (9 / 9)

- [x] [??· ?�?�보??(design-pages-spec/main.md#home) ??`home/HomePage.vue` · `/home` · 배선 부�???(?�니 ?�?�라?�·영???�넛·목표 배선 ?�료 / 주간 추세·?�??추천·최근 7?��? `/summaries`·`/recommendations` 미구?�으�?준비중)
- [x] [??FAB ?????�택 ?�트 ?��](design-pages-spec/main.md#fabPicker) ??`layouts/AppLayout.vue` · BottomSheet · 배선 ??(?�니 기록 / ?�토�??�작 모두 ?�결)
- [x] [?�시??(design-pages-spec/main.md#feed) ??`recipe/pages/FeedPage.vue` · `/feed` · 배선 ??· ???�그 ?�터??백엔??500 버그�?E2E 보류(spec QA 참조)
- [x] [??검??(????](design-pages-spec/main.md#feedSearch) ??`recipe/pages/FeedSearchPage.vue` · `/feed/search` · 배선 ??
- [x] [?�리 추천](design-pages-spec/main.md#recommend) ??`recommend/pages/RecommendPage.vue` · `/recommend` · 배선 부�???(`/recommendations`·`/recommendations/keywords` 미구????개발 ?�경?�서 ?�제 ?�시??목록?�로 ?��?
- [x] [?�상/?�시???�세](design-pages-spec/main.md#detail) ??`recipe/pages/RecipeDetailPage.vue` · `/recipes/:id` · 배선 ??(?�하??챗봇 FAB ?�함)
- [x] [???�라 만들�???(design-pages-spec/main.md#detailChapter) ??`recipe/pages/detail/DetailChapterTab.vue` · ?�세 ????· 배선 ??
- [x] [???�양 ??(design-pages-spec/main.md#detailNutrition) ??`recipe/pages/detail/DetailNutritionTab.vue` · ?�세 ????· 배선 ??(kcal·?�단지 ?�시�????�펙 ?�리?�트 주석 참조)
- [x] [??츄츄�?챗봇](design-pages-spec/main.md#chatbot) ??`chatbot/pages/ChatbotPage.vue` · `/recipes/:id/chat` · 배선 ??

## 기록 ?�로??(5 / 6)

- [x] [STEP 1 ?�사+?�진(1??](design-pages-spec/capture.md#capture1) ??`capture/CaptureStep1Page.vue` · `/capture` · 배선 ??
- [ ] [STEP 2 갤러�?(?��??? ?��](design-pages-spec/capture.md#capture2) ??_planned_
- [x] [STEP 3 ?�단 ?�낵�?(design-pages-spec/capture.md#capture3) ??`capture/components/GlobalAnalysisSnackbar.vue` · App.vue ?�역 ?�스??· 배선 ??
- [x] [?�진 분석 결과](design-pages-spec/capture.md#photoAnalysis) ??`capture/pages/MealResultPage.vue` · `/meals/:id` · 배선 ??
- [x] [??분석 결과 ?�정](design-pages-spec/capture.md#photoAnalysisEdit) ??`capture/components/PhotoAnalysisEditV1.vue` · `/meals/:id` (?�집 모드 ?��?) · 배선 ??
- [x] [?�└ ?�식 추�? (검??](design-pages-spec/capture.md#foodAdd) ??`capture/components/FoodAddSheet.vue` · BottomSheet · 배선 ??

## 마이 (10 / 24)

- [x] [?�간 ?�계](design-pages-spec/my.md#mypage) ??`me/pages/MyHubPage.vue` · `/me` · 배선 부�???(마이 ?�브 ?�·진???�선 / ?�간?�계 본구?��? `/summaries` 미구?�으�?준비중)
- [x] [???�정](design-pages-spec/my.md#settings) ??`me/pages/SettingsHubPage.vue` · `/me/settings` · 배선 ??
- [x] [?�└ ?�정 · ?�로???�집](design-pages-spec/my.md#setAccount) ??`me/pages/AccountSettingsPage.vue` · `/me/settings/account` · 배선 ??
- [x] [?�└ ?�정 · 비�?번호 변�?(design-pages-spec/my.md#setPassword) ??`me/pages/PasswordSettingsPage.vue` · `/me/settings/password` · 배선 ??(MSW 모킹 · ??BE `/auth/password/change`???�속 #15, 422+code 계약)
- [ ] [?�└ ?�정 · ?�결??계정](design-pages-spec/my.md#setLinked) ??_planned_
- [x] [?�└ ?�정 · 목표 ?�시 ?�정](design-pages-spec/my.md#setGoal) ??`me/pages/GoalSettingsPage.vue` · `/me/settings/goal` · 배선 ??
- [x] [?�└ ?�정 · ?�이???�보?�기](design-pages-spec/my.md#setExport) ??`me/pages/ExportDataPage.vue` · `/me/settings/export` · 배선 ??
- [x] [?�└ ?�정 · ?�용?��?](design-pages-spec/my.md#setTerms) ??`me/pages/TermsOfServicePage.vue` · `/me/settings/terms` · 배선 ??
- [x] [?�└ ?�정 · 개인?�보 처리방침](design-pages-spec/my.md#setPrivacy) ??`me/pages/PrivacyPolicyPage.vue` · `/me/settings/privacy` · 배선 ??
- [x] [???�진](design-pages-spec/my.md#photos) ??`me/pages/MyPhotosPage.vue` · `/me/settings/photos` · 배선 ??
- [x] [?�?�한 ?�시??(design-pages-spec/my.md#saved) ??`me/pages/SavedRecipesPage.vue` · `/me/saved` · 배선 ??(마이 ?�브(`/me`) ?�????�모바일 TabBar�?진입 ?�선 ?�결)
- [x] [???�상](design-pages-spec/my.md#myVideos) ??`me/pages/MyVideosPage.vue` · `/me/recipes` · 배선 ??(MSW 모킹 · ??BE `GET /me/recipes` 미구?? API.md §8 · 마이 ?�브 "???�상" ??진입 · status 배�? · 가?�오�?CTA 준비중)
- [x] [?????�상 ?�세 (?�시??](design-pages-spec/my.md#myVideoDetail) ??`recipe/pages/RecipeDetailPage.vue` ?�사??· `/recipes/:id` · 배선 ??(detail ?�사??+ is_owner ?�유???�션: ?��??�� `DELETE /recipes/{id}` ?�배??· ?�수??준비중 #23)
- [x] [?�└ ???�상 · ?�라 만들�?(design-pages-spec/my.md#myVideoDetailChapter) ??`recipe/pages/detail/DetailChapterTab.vue` ?�사??· ?�세 ????· 배선 ??
- [x] [?�└ ???�상 · ?�양](design-pages-spec/my.md#myVideoDetailNutrition) ??`recipe/pages/detail/DetailNutritionTab.vue` ?�사??· ?�세 ????· 배선 ??
- [ ] [???�상 가?�오�?(링크 ?�력)](design-pages-spec/my.md#importVideo) ??_planned_
- [ ] [???�상 가?�오�?(진행 �?](design-pages-spec/my.md#importVideo2) ??_planned_
- [ ] [???�상 가?�오�?(?�록 ???�정)](design-pages-spec/my.md#importVideo3) ??_planned_
- [ ] [?�└ 칼로�?�영?�성�??�집 (?�?�크�? ?��](design-pages-spec/my.md#importEditNutrition) ??_planned_
- [ ] [?�└ ?�료 ?�집 (?�?�크�? ?��](design-pages-spec/my.md#importEditIng) ??_planned_
- [ ] [?�└ 조리?�계 ?�집 (?�?�크�? ?��](design-pages-spec/my.md#importEditStep) ??_planned_
- [x] [?�토�??�이브러�?(design-pages-spec/my.md#storyLib) ??`story/pages/StoryLibraryPage.vue` · `/me/stories` · 배선 ??
- [x] [???�토�?�??�름 (?�션 메뉴) ?��](design-pages-spec/my.md#storyLibActions) ??`story/pages/StoryLibraryActionsPage.vue` · BottomSheet · 배선 ??
- [x] [??공유 ?�택 (카톡/?�스?�)](design-pages-spec/my.md#shareSheet) ??`story/pages/StoryLibrarySharePage.vue` · `StoryShareSurface` ?�사??· 배선 ??

## ?�토�?(4 / 4)

- [x] [?�토�??�작 (9:16)](design-pages-spec/story.md#story) ??`story/pages/StoryEditorPage.vue` · `/stories/new` · 배선 ??
- [x] [??공유 ?�택 ?�업 (?? ?��](design-pages-spec/story.md#storyShareSheet) ??`story/components/StoryShareSurface.vue` · BottomSheet · 배선 ??
- [x] [?????�진 ?�택 (최�?3?? ?��](design-pages-spec/story.md#storyPick) ??`story/pages/StoryPhotoPickerPage.vue` · `/stories/new/photos` · 배선 ??
- [x] [???�성 ?�토�??�인 (?�?�됨)](design-pages-spec/story.md#storyDone) ??`story/pages/StoryCompletePage.vue` · `/stories/:id/complete` · 배선 ??

