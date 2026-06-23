import './assets/main.css'

import { createApp } from 'vue'
import { createPinia } from 'pinia'
import piniaPluginPersistedstate from 'pinia-plugin-persistedstate'

import App from './App.vue'
import router from './router'

async function bootstrap() {
  const pinia = createPinia()
  pinia.use(piniaPluginPersistedstate)

  const app = createApp(App)
  app.use(pinia)
  app.use(router)
  // 가드의 비동기 hydrate가 첫 렌더 전에 resolve되도록 — 미인증 화면 깜빡임 방지
  await router.isReady()
  app.mount('#app')
}

bootstrap()
