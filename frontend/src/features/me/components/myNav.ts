// 마이 허브 서브 네비 정의(단일 소스) — 모바일 가로 탭(MyProfileTabs)·웹 사이드바(MyHubSidebar) 공용.
// to 가 없으면 비활성(준비중): 내 사진(#photos)·스토리(#storyLib)는 라우트 미연결.
export type MyNavKey = 'stats' | 'photos' | 'saved' | 'videos' | 'story'

export interface MyNavTab {
  key: MyNavKey
  label: string
  to?: string
}

export const MY_NAV_TABS: MyNavTab[] = [
  { key: 'stats', label: '통계', to: '/me' },
  { key: 'photos', label: '내 사진' },
  { key: 'saved', label: '저장', to: '/me/saved' },
  { key: 'videos', label: '내 영상', to: '/me/recipes' },
  { key: 'story', label: '스토리' },
]
