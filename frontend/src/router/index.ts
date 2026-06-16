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
    },
    {
      // #3(기록 ②)이 실제 분석 결과 페이지로 교체할 placeholder — 스낵바 "확인" 탭 대상.
      path: '/meals/:id',
      name: 'meal-result',
      component: () => import('@/features/capture/pages/MealResultPage.vue'),
      props: true,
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
    },
    {
      path: '/recipes/:id',
      name: 'recipe-detail',
      component: () => import('@/features/recipe/pages/RecipeDetailPage.vue'),
      props: true,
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
    },
  ],
})

applyAuthGuard(router)

export default router
