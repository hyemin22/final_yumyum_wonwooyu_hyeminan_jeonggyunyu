import { createRouter, createWebHistory } from 'vue-router'
import { applyAuthGuard } from './guard'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'intro',
      component: () => import('../pages/auth/IntroPage.vue'),
    },
    {
      path: '/auth/login',
      name: 'auth-login',
      component: () => import('../pages/auth/EmailLoginPage.vue'),
    },
    {
      path: '/auth/signup',
      name: 'auth-signup',
      component: () => import('../pages/auth/EmailSignupPage.vue'),
    },
    {
      path: '/onboard',
      name: 'onboard',
      component: () => import('../pages/onboard/OnboardEntryPage.vue'),
    },
    {
      path: '/onboard/profile',
      name: 'onboard-profile',
      component: () => import('../pages/onboard/app/ProfileStepPage.vue'),
    },
    {
      path: '/onboard/body',
      name: 'onboard-body',
      component: () => import('../pages/onboard/app/BodyStepPage.vue'),
    },
    {
      path: '/onboard/goal',
      name: 'onboard-goal',
      component: () => import('../pages/onboard/app/GoalStepPage.vue'),
    },
    {
      path: '/home',
      name: 'home',
      component: () => import('../pages/home/HomePage.vue'),
    },
    {
      path: '/capture',
      name: 'capture',
      component: () => import('../pages/capture/CaptureStep1Page.vue'),
    },
  ],
})

applyAuthGuard(router)

export default router
