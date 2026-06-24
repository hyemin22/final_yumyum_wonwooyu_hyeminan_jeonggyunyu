import type { MyNavKey } from './myNav'

export interface MySidebarStats {
  streak: number
  counts: Partial<Record<MyNavKey, number>>
  showProfileEdit: boolean
  showSettings: boolean
}

const BASE_COUNTS: Partial<Record<MyNavKey, number>> = {
  photos: 0,
  saved: 46,
  videos: 12,
  story: 24,
}

export function createMySidebarStats(
  counts: Partial<Record<MyNavKey, number>> = {},
  streak = 32,
): MySidebarStats {
  return {
    streak,
    counts: { ...BASE_COUNTS, ...counts },
    showProfileEdit: true,
    showSettings: true,
  }
}
