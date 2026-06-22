import { http } from '@/shared/services/http'

export type RecipeDifficulty = 'easy' | 'medium' | 'hard'
export type RecipeSort = 'latest' | 'popular' | 'shortest'

export interface RecipeListItem {
  id: number
  title: string
  thumbnail_url: string | null
  source: string
  duration_sec: number | null
  cook_minutes: number | null
  difficulty: RecipeDifficulty | null
  kcal: number | null
  save_count: number
  tags: string[]
  created_at: string
}

export interface RecipeListResponse {
  items: RecipeListItem[]
  next_cursor: string | null
}

export interface TagCount {
  id: number
  name: string
  recipe_count: number
}

export interface RecipeSearchResponse extends RecipeListResponse {
  match_count: number
  related_tags: TagCount[]
}

export interface RecipeSuggestion {
  keyword: string
  match_count: number
}

export interface RecipeSuggestionListResponse {
  items: RecipeSuggestion[]
}

export interface RecipeNutrition {
  kcal: number | null
  carb_g: number | null
  protein_g: number | null
  fat_g: number | null
}

export interface RecipeUploader {
  id: number
  nickname: string | null
  avatar_url: string | null
}

export interface RecipeIngredient {
  id: number
  name: string | null
  amount: number | null
  unit: string | null
  order_idx: number
}

export interface RecipeStep {
  id: number
  order_idx: number
  text: string | null
}

export interface RecipeDetail {
  id: number
  title: string
  source: string
  source_url: string
  thumbnail_url: string | null
  duration_sec: number | null
  cook_minutes: number | null
  difficulty: RecipeDifficulty | null
  save_count: number
  status: string
  nutrition: RecipeNutrition
  uploader: RecipeUploader | null
  tags: string[]
  ingredients: RecipeIngredient[]
  steps: RecipeStep[]
  is_saved: boolean
  is_owner: boolean
  created_at: string
  updated_at: string
}

export interface RecipeChapter {
  id: number
  order_idx: number
  start_sec: number
  end_sec: number
  title: string | null
  thumbnail_url: string | null
}

export interface RecipeChapterListResponse {
  items: RecipeChapter[]
}

export interface TagListResponse {
  items: TagCount[]
}

export interface RecipeSaveResponse {
  is_saved: boolean
  save_count: number
}

export interface RecipeFilters {
  tags?: string[]
  difficulties?: RecipeDifficulty[]
  maxMinutes?: number
  sort?: RecipeSort
  cursor?: string
  limit?: number
}

// 백엔드는 반복 키·쉼표 구분을 모두 정규화 수용(RecipeService.normalizeValues) —
// axios 기본 배열 직렬화(tags[]=)만 피하면 되므로 가장 단순한 쉼표 구분을 쓴다.
function filterParams(f: RecipeFilters) {
  return {
    tags: f.tags?.length ? f.tags.join(',') : undefined,
    difficulties: f.difficulties?.length ? f.difficulties.join(',') : undefined,
    max_minutes: f.maxMinutes,
    sort: f.sort,
    cursor: f.cursor,
    limit: f.limit,
  }
}

export const recipeService = {
  getRecipes: (filters: RecipeFilters = {}) =>
    http.get<RecipeListResponse>('/recipes', { params: filterParams(filters) }).then((r) => r.data),

  searchRecipes: (q: string, filters: RecipeFilters = {}) =>
    http
      .get<RecipeSearchResponse>('/recipes/search', { params: { q, ...filterParams(filters) } })
      .then((r) => r.data),

  getSuggestions: (q: string, limit = 5) =>
    http
      .get<RecipeSuggestionListResponse>('/recipes/search/suggestions', { params: { q, limit } })
      .then((r) => r.data),

  getRecipeDetail: (id: number) =>
    http.get<RecipeDetail>(`/recipes/${id}`).then((r) => r.data),

  getChapters: (id: number) =>
    http.get<RecipeChapterListResponse>(`/recipes/${id}/chapters`).then((r) => r.data),

  getTags: (limit = 8) =>
    http.get<TagListResponse>('/tags', { params: { limit } }).then((r) => r.data),

  postSave: (id: number) =>
    http.post<RecipeSaveResponse>(`/recipes/${id}/save`).then((r) => r.data),

  deleteSave: (id: number) =>
    http.delete<RecipeSaveResponse>(`/recipes/${id}/save`).then((r) => r.data),

  // 소유자 영상/레시피 삭제 (DELETE /recipes/{id} — RecipeController, 204). 내 영상 상세(my.md#myVideoDetail).
  deleteRecipe: (id: number) => http.delete(`/recipes/${id}`).then(() => undefined),
}
