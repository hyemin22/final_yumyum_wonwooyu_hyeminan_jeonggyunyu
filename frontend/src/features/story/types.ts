import { z } from 'zod'

export const STORY_KINDS = ['today', 'weekly'] as const
export type StoryKind = (typeof STORY_KINDS)[number]

/**
 * story API는 snake_case DTO를 그대로 검증하고, `api.ts`에서 화면용 camelCase 타입으로 변환한다.
 * presigned `photo_url`은 null 허용이 문서에 없으므로 string으로 엄격 검증한다.
 */
export const PhotoSourceDtoSchema = z.object({
  meal_entry_id: z.number(),
  slot: z.string(),
  slot_label: z.string().nullable(),
  photo_url: z.string(),
  eaten_at: z.string(),
  kcal: z.number().nullable(),
  carb_g: z.number().nullable(),
  protein_g: z.number().nullable(),
  fat_g: z.number().nullable(),
})

export const StoryPhotoDtoSchema = z.object({
  meal_entry_id: z.number(),
  photo_url: z.string(),
  order_idx: z.number().int().nonnegative(),
})

export const StoryDtoSchema = z.object({
  id: z.number(),
  kind: z.enum(STORY_KINDS),
  date: z.string(),
  total_kcal: z.number().nullable(),
  carb_g: z.number().nullable(),
  protein_g: z.number().nullable(),
  fat_g: z.number().nullable(),
  photos: z.array(StoryPhotoDtoSchema),
  created_at: z.string(),
})

export const StoryListResponseDtoSchema = z.object({
  items: z.array(StoryDtoSchema),
  next_cursor: z.string().nullable().optional(),
})

export const CreateStoryBodySchema = z.object({
  kind: z.enum(STORY_KINDS),
  date: z.string(),
  photo_ids: z.array(z.number().int().positive()).min(1).max(3),
})

export type PhotoSourceDto = z.infer<typeof PhotoSourceDtoSchema>
export type StoryPhotoDto = z.infer<typeof StoryPhotoDtoSchema>
export type StoryDto = z.infer<typeof StoryDtoSchema>
export type StoryListResponseDto = z.infer<typeof StoryListResponseDtoSchema>
export type CreateStoryBodyDto = z.infer<typeof CreateStoryBodySchema>

export interface StoryNutrition {
  totalKcal: number | null
  carbG: number | null
  proteinG: number | null
  fatG: number | null
}

export interface PhotoSource {
  mealEntryId: number
  slot: string
  slotLabel: string | null
  photoUrl: string
  eatenAt: string
  nutrition: {
    kcal: number | null
    carbG: number | null
    proteinG: number | null
    fatG: number | null
  }
}

export interface StoryPhoto {
  mealEntryId: number
  photoUrl: string
  orderIndex: number
}

export interface Story {
  id: number
  kind: StoryKind
  date: string
  nutrition: StoryNutrition
  photos: StoryPhoto[]
  createdAt: string
}

export interface StoryDraft {
  kind: StoryKind
  date: string
  selectedPhotoIds: number[]
}

export interface CreateStoryBody {
  kind: StoryKind
  date: string
  photoIds: number[]
}

export interface StoryListResponse {
  items: Story[]
  next_cursor: string | null
}
