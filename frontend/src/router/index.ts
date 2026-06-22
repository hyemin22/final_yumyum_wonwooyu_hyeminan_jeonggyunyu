import { createRouter, createWebHistory } from 'vue-router'
import { applyAuthGuard } from './guard'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  // 뒤로가기 시 목록 스크롤 복원(B2-2) — 페이지는 window 스크롤 레이아웃이어야 동작
  scrollBehavior(to, from, savedPosition) {
    return savedPosition ?? { top: 0 }
  },
  routes: [
    {
      path: '/',
      name: 'intro',
      component: () => import('@/features/auth/pages/IntroPage.vue'),
    },
    {
      path: '/auth/login',
      name: 'auth-login',
      component: () => import('@/features/auth/pages/EmailLoginPage.vue'),
    },
    {
      path: '/auth/signup',
      name: 'auth-signup',
      component: () => import('@/features/auth/pages/EmailSignupPage.vue'),
    },
    {
      path: '/auth/forgot',
      name: 'auth-forgot',
      component: () => import('@/features/auth/pages/EmailForgotPage.vue'),
    },
    {
      path: '/auth/reset',
      name: 'auth-reset',
      component: () => import('@/features/auth/pages/EmailResetPage.vue'),
    },
    {
      path: '/auth/kakao/callback',
      name: 'auth-kakao-callback',
      component: () => import('@/features/auth/pages/KakaoCallbackPage.vue'),
    },
    {
      path: '/onboard',
      name: 'onboard',
      component: () => import('@/features/onboard/pages/OnboardEntryPage.vue'),
    },
    {
      path: '/onboard/profile',
      name: 'onboard-profile',
      component: () => import('@/features/onboard/pages/app/ProfileStepPage.vue'),
    },
    {
      path: '/onboard/body',
      name: 'onboard-body',
      component: () => import('@/features/onboard/pages/app/BodyStepPage.vue'),
    },
    {
      path: '/onboard/goal',
      name: 'onboard-goal',
      component: () => import('@/features/onboard/pages/app/GoalStepPage.vue'),
    },
    {
      path: '/home',
      name: 'home',
      component: () => import('@/features/home/pages/HomePage.vue'),
      // 데스크톱 웹 바 + 모바일 탭바(home). variant 없음 → 모바일 헤더 없음(프로토타입 준수).
      meta: { chrome: true, tab: 'home' },
    },
    {
      path: '/capture',
      name: 'capture',
      component: () => import('@/features/capture/pages/CaptureStep1Page.vue'),
      // 푸시/백 페이지: 셸 헤더(뒤로 + 제목). 탭바 없음. back=router.back().
      meta: { chrome: true, variant: 'back', title: '끼니 기록' },
    },
    {
      // #3(기록 ②)이 실제 분석 결과 페이지로 교체할 placeholder — 스낵바 "확인" 탭 대상.
      path: '/meals/:id',
      name: 'meal-result',
      component: () => import('@/features/capture/pages/MealResultPage.vue'),
      props: true,
      // 전역 분석 스낵바에서 진입 → "뒤로"는 홈 의미. backTo로 router.push('/home') 보존.
      meta: { chrome: true, variant: 'back', title: '분석 결과', backTo: '/home' },
    },
    {
      path: '/feed',
      name: 'feed',
      component: () => import('@/features/recipe/pages/FeedPage.vue'),
      meta: { chrome: true, variant: 'home', title: '레시피', tab: 'feed', search: true },
    },
    {
      path: '/feed/search',
      name: 'feed-search',
      component: () => import('@/features/recipe/pages/FeedSearchPage.vue'),
      // 검색 폼이 곧 헤더 콘텐츠 — 셸이 모바일 바를 폼 teleport 영역으로 대체(제목 없음).
      meta: { chrome: true, variant: 'back', search: true },
    },
    {
      path: '/recommend',
      name: 'recommend',
      component: () => import('@/features/recommend/pages/RecommendPage.vue'),
      meta: { chrome: true, tab: 'recommend' },
    },
    {
      path: '/recipes/:id',
      name: 'recipe-detail',
      component: () => import('@/features/recipe/pages/RecipeDetailPage.vue'),
      props: true,
      // 셸 헤더 제목 = fetch된 레시피 제목(useAppHeader.setTitle). meta.title은 폴백.
      meta: { chrome: true, variant: 'back', title: '레시피 상세' },
    },
    {
      path: '/recipes/:id/chat',
      name: 'recipe-chat',
      component: () => import('@/features/chatbot/pages/ChatbotPage.vue'),
      props: true,
      // 푸시/백 페이지: 셸 헤더(뒤로 + 제목). 탭바 없음. back=router.back().
      meta: { chrome: true, variant: 'back', title: '츄츄츄' },
    },
    {
      path: '/me',
      name: 'me',
      component: () => import('@/features/me/pages/MyHubPage.vue'),
      // 데스크톱 웹 바 + 모바일 헤더(title='마이' + ⚙ teleport) + 탭바(mypage).
      meta: { chrome: true, variant: 'home', title: '마이', tab: 'mypage' },
    },
    {
      path: '/me/saved',
      name: 'me-saved',
      component: () => import('@/features/me/pages/SavedRecipesPage.vue'),
      // 푸시/백 페이지: 셸 헤더(뒤로 + 제목). 탭바 없음. back=router.back().
      meta: { chrome: true, variant: 'back', title: '저장한 레시피' },
    },
    {
      path: '/me/recipes',
      name: 'me-recipes',
      component: () => import('@/features/me/pages/MyVideosPage.vue'),
      // 내 영상 = 마이 허브 탭 화면(프로토타입 정합, #28). 모바일 헤더(title='마이' + ⚙ teleport)
      // + 탭바(mypage). 페이지 자체가 프로필 헤더·가로 탭/웹 사이드바 크롬을 렌더.
      meta: { chrome: true, variant: 'home', title: '마이', tab: 'mypage' },
    },
    // ── 영상 가져오기(import) 플로우 #23 — 전부 보호 라우트(로그인 필요). ──
    // 웹 캡처 URL(/me/videos/:id/edit) 기준 /me/videos/* 네임스페이스.
    {
      path: '/me/videos/import',
      name: 'me-video-import',
      component: () => import('@/features/me/pages/videos/ImportVideoPage.vue'),
      meta: { chrome: true, variant: 'back', title: '내 영상 가져오기' },
    },
    {
      path: '/me/videos/import/:id',
      name: 'me-video-import-progress',
      component: () => import('@/features/me/pages/videos/ImportProgressPage.vue'),
      props: true,
      meta: { chrome: true, variant: 'back', title: '등록 중' },
    },
    {
      path: '/me/videos/:id/edit',
      name: 'me-video-edit',
      component: () => import('@/features/me/pages/videos/VideoEditHubPage.vue'),
      props: true,
      // 셸 헤더 제목 = '영상 수정'. 저장 액션은 페이지가 헤더 슬롯으로 teleport.
      meta: { chrome: true, variant: 'back', title: '영상 수정' },
    },
    {
      // 앱 전용 풀스크린 편집(웹은 수정 허브 우측 패널 인라인으로 흡수).
      path: '/me/videos/:id/edit/nutrition',
      name: 'me-video-edit-nutrition',
      component: () => import('@/features/me/pages/videos/VideoEditNutritionPage.vue'),
      props: true,
      meta: { chrome: true, variant: 'back', title: '칼로리 수정' },
    },
    {
      path: '/me/videos/:id/edit/ingredients',
      name: 'me-video-edit-ingredients',
      component: () => import('@/features/me/pages/videos/VideoEditIngredientsPage.vue'),
      props: true,
      meta: { chrome: true, variant: 'back', title: '재료 수정' },
    },
    {
      path: '/me/videos/:id/edit/steps',
      name: 'me-video-edit-steps',
      component: () => import('@/features/me/pages/videos/VideoEditStepsPage.vue'),
      props: true,
      meta: { chrome: true, variant: 'back', title: '조리 단계 수정' },
    },
    {
      path: '/me/settings',
      name: 'me-settings',
      component: () => import('@/features/me/pages/SettingsHubPage.vue'),
      // 푸시/백 페이지: 셸 헤더(뒤로 + 제목). 탭바 없음. back=router.back().
      meta: { chrome: true, variant: 'back', title: '설정' },
    },
    {
      path: '/me/settings/account',
      name: 'me-settings-account',
      component: () => import('@/features/me/pages/AccountSettingsPage.vue'),
      // 푸시/백 페이지: 셸 헤더(뒤로 + 제목). 탭바 없음. back=router.back().
      meta: { chrome: true, variant: 'back', title: '프로필 편집' },
    },
    {
      path: '/me/settings/goal',
      name: 'me-settings-goal',
      component: () => import('@/features/me/pages/GoalSettingsPage.vue'),
      // 푸시/백 페이지: 셸 헤더(뒤로 + 제목). 탭바 없음. back=router.back().
      meta: { chrome: true, variant: 'back', title: '목표 다시 설정' },
    },
    {
      path: '/me/settings/password',
      name: 'me-settings-password',
      component: () => import('@/features/me/pages/PasswordSettingsPage.vue'),
      // 푸시/백 페이지: 셸 헤더(뒤로 + 제목). 탭바 없음. back=router.back().
      meta: { chrome: true, variant: 'back', title: '비밀번호 변경' },
    },
  ],
})

applyAuthGuard(router)

export default router
