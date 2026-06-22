import { createRouter, createWebHistory } from 'vue-router'
import { applyAuthGuard } from './guard'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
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
      meta: { chrome: true, tab: 'home' },
    },
    {
      path: '/capture',
      name: 'capture',
      component: () => import('@/features/capture/pages/CaptureStep1Page.vue'),
      meta: { chrome: true, variant: 'back', title: '끼니 기록' },
    },
    {
      path: '/meals/:id',
      name: 'meal-result',
      component: () => import('@/features/capture/pages/MealResultPage.vue'),
      props: true,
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
      meta: { chrome: true, variant: 'back', title: '레시피 상세' },
    },
    {
      path: '/recipes/:id/chat',
      name: 'recipe-chat',
      component: () => import('@/features/chatbot/pages/ChatbotPage.vue'),
      props: true,
      meta: { chrome: true, variant: 'back', title: '츄츄츄' },
    },
    {
      path: '/me',
      name: 'me',
      component: () => import('@/features/me/pages/MyHubPage.vue'),
      meta: { chrome: true, variant: 'home', title: '마이', tab: 'mypage' },
    },
    {
      path: '/me/saved',
      name: 'me-saved',
      component: () => import('@/features/me/pages/SavedRecipesPage.vue'),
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
    {
      path: '/me/settings',
      name: 'me-settings',
      component: () => import('@/features/me/pages/SettingsHubPage.vue'),
      meta: { chrome: true, variant: 'back', title: '설정' },
    },
    {
      path: '/me/settings/account',
      name: 'me-settings-account',
      component: () => import('@/features/me/pages/AccountSettingsPage.vue'),
      meta: { chrome: true, variant: 'back', title: '프로필 편집' },
    },
    {
      path: '/me/settings/goal',
      name: 'me-settings-goal',
      component: () => import('@/features/me/pages/GoalSettingsPage.vue'),
      meta: { chrome: true, variant: 'back', title: '목표 다시 설정' },
    },
    {
      path: '/me/settings/password',
      name: 'me-settings-password',
      component: () => import('@/features/me/pages/PasswordSettingsPage.vue'),
      meta: { chrome: true, variant: 'back', title: '비밀번호 변경' },
    },
    {
      path: '/me/settings/photos',
      name: 'me-settings-photos',
      component: () => import('@/features/me/pages/MyPhotosPage.vue'),
      meta: { chrome: true, variant: 'back', title: '내 사진' },
    },
    {
      path: '/me/settings/linked',
      name: 'me-settings-linked',
      component: () => import('@/features/me/pages/LinkedAccountsPage.vue'),
      meta: { chrome: true, variant: 'back', title: '연결된 계정' },
    },
    {
      path: '/me/settings/export',
      name: 'me-settings-export',
      component: () => import('@/features/me/pages/ExportDataPage.vue'),
      meta: { chrome: true, variant: 'back', title: '내 데이터 내보내기' },
    },
    {
      path: '/me/settings/terms',
      name: 'me-settings-terms',
      component: () => import('@/features/me/pages/TermsOfServicePage.vue'),
      meta: { chrome: true, variant: 'back', title: '이용약관' },
    },
    {
      path: '/me/settings/privacy',
      name: 'me-settings-privacy',
      component: () => import('@/features/me/pages/PrivacyPolicyPage.vue'),
      meta: { chrome: true, variant: 'back', title: '개인정보 처리방침' },
    },
    {
      path: '/stories/new',
      name: 'story-create',
      component: () => import('@/features/story/pages/StoryEditorPage.vue'),
      meta: { chrome: true, variant: 'back', title: '스토리 만들기' },
      children: [
        {
          path: 'photos',
          name: 'story-photo-picker',
          component: () => import('@/features/story/pages/StoryPhotoPickerPage.vue'),
          meta: { chrome: true, variant: 'back', title: '사진 선택' },
        },
      ],
    },
    {
      path: '/stories/:id/complete',
      name: 'story-complete',
      component: () => import('@/features/story/pages/StoryCompletePage.vue'),
      props: true,
      meta: { chrome: true, variant: 'back', title: '스토리 완료' },
    },
    {
      path: '/me/stories',
      name: 'story-library',
      component: () => import('@/features/story/pages/StoryLibraryPage.vue'),
      meta: { chrome: true, variant: 'back', title: '내 스토리' },
    },
    {
      path: '/me/stories/:id/actions',
      name: 'story-library-actions',
      component: () => import('@/features/story/pages/StoryLibraryActionsPage.vue'),
      props: true,
      meta: { chrome: true, variant: 'back', title: '스토리 관리' },
    },
    {
      path: '/me/stories/:id/share',
      name: 'story-library-share',
      component: () => import('@/features/story/pages/StoryLibrarySharePage.vue'),
      props: true,
      meta: { chrome: true, variant: 'back', title: '스토리 공유' },
    },
  ],
})

applyAuthGuard(router)
export default router
