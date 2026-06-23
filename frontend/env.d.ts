/// <reference types="vite/client" />
/// <reference types="unplugin-icons/types/vue" />

import 'vue-router'

// 이 파일은 위 `import` 로 모듈이 된다. 모듈 안의 ambient 선언은 전역이 아니므로,
// ImportMetaEnv/ImportMeta 는 `declare global` 로 감싸 vite/client 전역과 계속 병합되게 한다.
declare global {
  interface ImportMetaEnv {
    readonly VITE_API_BASE_URL: string
    readonly VITE_KAKAO_CLIENT_ID: string
  }

  interface ImportMeta {
    readonly env: ImportMetaEnv
  }
}

declare module 'vue-router' {
  interface RouteMeta {
    /** opt-in flag; when unset the route renders NO header/tabbar (bare). */
    chrome?: true
    /** mobile app-header style. */
    variant?: 'home' | 'back' | 'title'
    /** static header title. */
    title?: string
    /** which bottom TabBar tab is active; presence also means "show the tabbar". */
    tab?: 'home' | 'feed' | 'recommend' | 'mypage'
    /** route hosts the search header. */
    search?: boolean
    /** overrides the shell back button target (default: router.back()). */
    backTo?: string
  }
}
