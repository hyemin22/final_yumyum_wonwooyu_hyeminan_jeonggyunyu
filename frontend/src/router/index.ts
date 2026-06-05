import { createRouter, createWebHistory } from 'vue-router'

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

export default router
