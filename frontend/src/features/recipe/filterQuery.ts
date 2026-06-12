import type { LocationQuery, LocationQueryRaw } from 'vue-router'
import type { RecipeDifficulty, RecipeSort, TagCount } from './api'
import type { RecipeFilterState } from './components/RecipeFilterBar.vue'

/**
 * 필터 상태 ↔ 라우트 query 동기화 — URL이 단일 진실 소스(B2-3).
 * 뒤로가기·새로고침 복원이 store 없이 해결된다. 기본값은 query에서 생략한다.
 */

const DIFFICULTIES: RecipeDifficulty[] = ['easy', 'medium', 'hard']
const SORTS: RecipeSort[] = ['latest', 'popular', 'shortest']
const MINUTES = [15, 30, 60]

export function filtersFromQuery(query: LocationQuery): RecipeFilterState {
  const tags =
    typeof query.tags === 'string' && query.tags ? query.tags.split(',').filter(Boolean) : []

  const difficulties =
    typeof query.difficulties === 'string'
      ? (query.difficulties.split(',').filter((d) => DIFFICULTIES.includes(d as RecipeDifficulty)) as RecipeDifficulty[])
      : []

  const minutes = Number(query.max_minutes)
  const maxMinutes = MINUTES.includes(minutes) ? minutes : null

  const sort = SORTS.includes(query.sort as RecipeSort) ? (query.sort as RecipeSort) : 'latest'

  return { tags, difficulties, maxMinutes, sort }
}

/**
 * 선택된 태그를 옵션 목록에 병합 — related_tags(선택 태그 제외)·인기 태그 상위 N에
 * 선택 태그가 빠져 있으면 칩이 사라져 해제할 수 없게 되는 것을 방지한다.
 */
export function withSelectedTags(options: TagCount[], selected: string[]): TagCount[] {
  const missing = selected
    .filter((name) => !options.some((t) => t.name === name))
    .map((name, i) => ({ id: -(i + 1), name, recipe_count: 0 }))
  return [...missing, ...options]
}

export function queryFromFilters(filters: RecipeFilterState): LocationQueryRaw {
  const query: LocationQueryRaw = {}
  if (filters.tags.length) query.tags = filters.tags.join(',')
  if (filters.difficulties.length) query.difficulties = filters.difficulties.join(',')
  if (filters.maxMinutes !== null) query.max_minutes = String(filters.maxMinutes)
  if (filters.sort !== 'latest') query.sort = filters.sort
  return query
}
