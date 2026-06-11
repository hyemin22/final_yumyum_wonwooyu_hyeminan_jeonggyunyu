import { createRouter, createWebHistory } from 'vue-router'
import { applyAuthGuard } from './guard'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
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
    },
    {
      path: '/capture',
      name: 'capture',
      component: () => import('@/features/capture/pages/CaptureStep1Page.vue'),
    },
  ],
})

applyAuthGuard(router)

export default router
