import { inject, provide, readonly, ref, type InjectionKey, type Ref } from 'vue'

/**
 * 영속 헤더(AppHeader)로 페이지가 동적 콘텐츠를 밀어넣는 escape-hatch (#9).
 *
 * - 동적 title/action 세터: 페이지가 fetch 후 헤더 제목/액션을 갱신(C6 RecipeDetail).
 * - teleport target id: 임의의 stateful 마크업을 헤더 안으로 teleport(C7 FeedSearch).
 *
 * **provider-optional**: AppLayout 바깥(예: 페이지를 단독 mount 하는 유닛 테스트)에서
 * 호출되면 절대 throw 하지 않는 NO-OP 로 동작한다 — 세터는 아무 일도 하지 않고
 * teleport 는 비활성(null)이다. 덕분에 기존 페이지 스펙은 페이지를 그대로 직접
 * mount 할 수 있다.
 */

/** AppHeader 로 teleport 할 때 사용하는 안정적인 DOM id. */
export const APP_HEADER_SLOT_ID = 'app-header-slot'

/** 검색 페이지가 폼 전체를 헤더 본문으로 teleport 할 때 쓰는 DOM id — 모바일 바 (C7 FeedSearch). */
export const APP_HEADER_SEARCH_SLOT_ID = 'app-header-search-slot'

/** 검색 페이지가 폼 전체를 헤더 본문으로 teleport 할 때 쓰는 DOM id — 데스크톱 웹 바 (C7 FeedSearch). */
export const APP_HEADER_SEARCH_SLOT_DESKTOP_ID = 'app-header-search-slot-desktop'

export interface AppHeaderContext {
  /** 헤더에 표시할 동적 제목. null 이면 meta.title 로 폴백. */
  title: Ref<string | null>
  /** 헤더 우측 액션 영역 라벨(현재는 텍스트 액션만). */
  action: Ref<string | null>
  setTitle: (value: string | null) => void
  setAction: (value: string | null) => void
  /** 페이지가 teleport 대상으로 쓸 target selector. provider 가 있을 때만 non-null. */
  teleportTarget: string | null
  /** title/action/teleport 상태 초기화 (라우트 변경·언마운트 시). */
  reset: () => void
}

export const appHeaderKey: InjectionKey<AppHeaderContext> = Symbol('app-header')

/**
 * AppLayout 에서 1회 호출해 실제 provider 를 구성한다.
 * 반환값은 AppHeader 렌더링에 쓰는 reactive 상태 + reset.
 */
export function provideAppHeader(): AppHeaderContext {
  const title = ref<string | null>(null)
  const action = ref<string | null>(null)

  const reset = () => {
    title.value = null
    action.value = null
  }

  const ctx: AppHeaderContext = {
    title,
    action,
    setTitle: (value) => {
      title.value = value
    },
    setAction: (value) => {
      action.value = value
    },
    teleportTarget: `#${APP_HEADER_SLOT_ID}`,
    reset,
  }

  provide(appHeaderKey, ctx)
  return ctx
}

/** provider 가 없을 때 쓰는 NO-OP — 세터는 무동작, teleport 비활성. */
const noopContext: AppHeaderContext = {
  title: readonly(ref<string | null>(null)) as Ref<string | null>,
  action: readonly(ref<string | null>(null)) as Ref<string | null>,
  setTitle: () => {},
  setAction: () => {},
  teleportTarget: null,
  reset: () => {},
}

/**
 * 페이지에서 호출하는 공개 API. AppLayout 안이면 실제 provider 로 해석되고,
 * 바깥(단독 mount)이면 NO-OP 를 돌려준다 — 절대 throw 하지 않는다.
 */
export function useAppHeader(): AppHeaderContext {
  return inject(appHeaderKey, noopContext)
}
