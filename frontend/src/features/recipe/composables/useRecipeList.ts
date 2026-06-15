import type { RecipeListItem, RecipeListResponse } from '../api'
import { useCursorList } from '@/shared/composables/useCursorList'

type Fetcher = (cursor?: string) => Promise<RecipeListResponse>

/**
 * 레시피 도메인 cursor 리스트 — useCursorList<RecipeListItem>의 타입 고정 래퍼.
 * 도메인 무관 로직(seq race 가드·single-flight·reset/append)은 shared/composables/useCursorList.
 */
export function useRecipeList(fetcher: Fetcher) {
  return useCursorList<RecipeListItem>(fetcher)
}
