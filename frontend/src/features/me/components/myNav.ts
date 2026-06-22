export type MyNavKey = 'stats' | 'photos' | 'saved' | 'videos' | 'story'

export interface MyNavTab {
  key: MyNavKey
  label: string
  to?: string
}

export const MY_NAV_TABS: MyNavTab[] = [
  { key: 'stats', label: '통계', to: '/me' },
  { key: 'photos', label: '내 사진', to: '/me/settings/photos' },
  { key: 'saved', label: '저장', to: '/me/saved' },
  { key: 'videos', label: '내 영상', to: '/me/recipes' },
  { key: 'story', label: '스토리', to: '/me/stories' },
]
