import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'
import tailwindcss from '@tailwindcss/vite'
import Icons from 'unplugin-icons/vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueDevTools(),
    tailwindcss(),
    Icons({ compiler: 'vue3' }),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
  },
  server: {
    // Windows Docker bind-mount는 inotify 이벤트 미전달 → polling으로 HMR 보장.
    // VITE_USE_POLLING은 compose.windows.yaml 컨테이너 환경에서만 true,
    // 맥/Linux 호스트 Vite(./dev)에선 미설정 → false(기본 동작 유지).
    watch: { usePolling: !!process.env.VITE_USE_POLLING },
  },
})
