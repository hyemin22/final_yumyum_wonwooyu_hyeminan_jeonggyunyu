import { http } from '@/shared/services/http'
import { parseOrThrow } from '@/shared/services/parse'
import {
  CreateStoryBodySchema,
  PhotoSourceDtoSchema,
  StoryDtoSchema,
  StoryListResponseDtoSchema,
  type CreateStoryBody,
  type PhotoSource,
  type PhotoSourceDto,
  type Story,
  type StoryDto,
  type StoryListResponse,
} from './types'

export const STORY_LIBRARY_PAGE_SIZE = 20

function toPhotoSource(dto: PhotoSourceDto): PhotoSource {
  return {
    mealEntryId: dto.meal_entry_id,
    slot: dto.slot,
    slotLabel: dto.slot_label,
    photoUrl: dto.photo_url,
    eatenAt: dto.eaten_at,
    nutrition: {
      kcal: dto.kcal,
      carbG: dto.carb_g,
      proteinG: dto.protein_g,
      fatG: dto.fat_g,
    },
  }
}

function toStory(dto: StoryDto): Story {
  return {
    id: dto.id,
    kind: dto.kind,
    date: dto.date,
    nutrition: {
      totalKcal: dto.total_kcal,
      carbG: dto.carb_g,
      proteinG: dto.protein_g,
      fatG: dto.fat_g,
    },
    photos: [...dto.photos]
      .sort((a, b) => a.order_idx - b.order_idx)
      .map((photo) => ({
        mealEntryId: photo.meal_entry_id,
        photoUrl: photo.photo_url,
        orderIndex: photo.order_idx,
      })),
    createdAt: dto.created_at,
  }
}

function toCreateStoryBody(body: CreateStoryBody) {
  return parseOrThrow(CreateStoryBodySchema, {
    kind: body.kind,
    date: body.date,
    photo_ids: body.photoIds,
  })
}

export const storyApi = {
  getPhotoSources: (date: string): Promise<PhotoSource[]> =>
    http
      .get('/stories/photo-sources', { params: { date } })
      .then((r) => parseOrThrow(PhotoSourceDtoSchema.array(), r.data).map(toPhotoSource)),

  createStory: (body: CreateStoryBody): Promise<Story> =>
    http.post('/stories', toCreateStoryBody(body)).then((r) => toStory(parseOrThrow(StoryDtoSchema, r.data))),

  getMyStories: (params: { cursor?: string; limit?: number } = {}): Promise<StoryListResponse> =>
    http
      .get('/me/stories', {
        params: {
          ...(params.cursor && { cursor: params.cursor }),
          limit: params.limit ?? STORY_LIBRARY_PAGE_SIZE,
        },
      })
      .then((r) => {
        const dto = parseOrThrow(StoryListResponseDtoSchema, r.data)
        return {
          items: dto.items.map(toStory),
          next_cursor: dto.next_cursor,
        }
      }),

  getStory: (storyId: number): Promise<Story> =>
    http.get(`/stories/${storyId}`).then((r) => toStory(parseOrThrow(StoryDtoSchema, r.data))),

  deleteStory: (storyId: number): Promise<void> =>
    http.delete(`/stories/${storyId}`).then(() => undefined),
}
