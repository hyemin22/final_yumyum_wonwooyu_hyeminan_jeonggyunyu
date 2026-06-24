import type { MyNavKey } from './myNav'

export interface MySidebarStats {
  streak: number
  counts: Partial<Record<MyNavKey, number>>
  showProfileEdit: boolean
  showSettings: boolean
}
