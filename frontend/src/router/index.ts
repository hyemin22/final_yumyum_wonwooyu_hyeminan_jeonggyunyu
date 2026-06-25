import { createRouter, createWebHistory } from 'vue-router'
import { applyAuthGuard } from './guard'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  scrollBehavior(_to, _from, savedPosition) {
    return savedPosition ?? { top: 0 }
  },
  routes: [
    {
      // IntroPage는 /auth/login으로 통합 — 기존 { name: 'intro' } 참조(http.ts·SettingsHubPage)가
      // 유효하게 동작하도록 named redirect로 유지
      path: '/',
      name: 'intro',
      redirect: { name: 'auth-login' },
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
      meta: { chrome: true, variant: 'back', search: true, tab: 'feed' },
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
      // /recipes/:id/chat 딥링크·북마크 하위호환 리다이렉트 — 챗이 모달로 전환된 이후에도
      // 외부 공유 URL이 레시피 상세로 착지하도록 유지한다.
      path: '/recipes/:id/chat',
      redirect: (to) => ({ name: 'recipe-detail', params: { id: to.params.id } }),
    },
    {
      // /me 탭 그룹 — MyTabsLayout이 사이드바/탭을 1회만 마운트하고 RouterView로 자식 교체.
      // 자식 name·URL 보존 → 기존 RouterLink·router.push 호출부 수정 불필요.
      // /me/videos/*·/me/settings/*는 풀스크린 플로우라 형제 라우트로 분리 유지.
      path: '/me',
      component: () => import('@/features/me/components/MyTabsLayout.vue'),
      meta: { chrome: true },
      children: [
        {
          path: '',
          name: 'me',
          component: () => import('@/features/me/pages/MyHubPage.vue'),
          meta: { variant: 'home', title: '마이', tab: 'mypage' },
        },
        {
          path: 'photos',
          name: 'me-photos',
          component: () => import('@/features/me/pages/MyPhotosPage.vue'),
          meta: { variant: 'home', title: '마이', tab: 'mypage' },
        },
        {
          path: 'saved',
          name: 'me-saved',
          component: () => import('@/features/me/pages/SavedRecipesPage.vue'),
          meta: { variant: 'back', title: '저장한 레시피' },
        },
        {
          path: 'recipes',
          name: 'me-recipes',
          component: () => import('@/features/me/pages/MyVideosPage.vue'),
          meta: { variant: 'home', title: '마이', tab: 'mypage' },
        },
        {
          path: 'stories',
          name: 'story-library',
          component: () => import('@/features/story/pages/StoryLibraryPage.vue'),
          meta: { variant: 'back', title: '내 스토리' },
        },
      ],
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
      path: '/me/settings/linked',
      name: 'me-settings-linked',
      component: () => import('@/features/me/pages/LinkedAccountsPage.vue'),
      meta: { chrome: true, variant: 'back', title: '연결된 계정' },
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
      meta: { chrome: true, variant: 'back', title: '스토리 만들기', backTo: '/' },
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
      path: '/stories/:id',
      name: 'story-detail',
      component: () => import('@/features/story/pages/StoryCompletePage.vue'),
      props: true,
      meta: { chrome: true, variant: 'back', title: '스토리 상세', backTo: '/me/stories' },
    },
  ],
})

applyAuthGuard(router)
export default router
