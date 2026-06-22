import { computed, inject, provide, ref, type ComputedRef, type InjectionKey, type Ref } from 'vue'
import { storyApi } from '../api'
import type { PhotoSource, StoryDraft, StoryKind, StoryPhoto } from '../types'

export interface UseStoryDraft {
  draft: Ref<StoryDraft>
  photoSources: Ref<PhotoSource[]>
  loadingSources: Ref<boolean>
  selectedPhotoSources: ComputedRef<PhotoSource[]>
  selectedStoryPhotos: ComputedRef<StoryPhoto[]>
  canOpenShare: ComputedRef<boolean>
  setDate: (date: string) => Promise<void>
  setKind: (kind: StoryKind) => void
  togglePhotoSelection: (mealEntryId: number) => void
  clearSelection: () => void
  hydratePhotoSources: () => Promise<void>
}

const STORY_DRAFT_KEY: InjectionKey<UseStoryDraft> = Symbol('story-draft')

function todayString(): string {
  const now = new Date()
  const yyyy = now.getFullYear()
  const mm = String(now.getMonth() + 1).padStart(2, '0')
  const dd = String(now.getDate()).padStart(2, '0')
  return `${yyyy}-${mm}-${dd}`
}

export function createStoryDraft(): UseStoryDraft {
  const draft = ref<StoryDraft>({
    kind: 'today',
    date: todayString(),
    selectedPhotoIds: [],
  })
  const photoSources = ref<PhotoSource[]>([])
  const loadingSources = ref(false)

  const selectedPhotoSources = computed(() =>
    draft.value.selectedPhotoIds
      .map((mealEntryId) => photoSources.value.find((source) => source.mealEntryId === mealEntryId) ?? null)
      .filter((source): source is PhotoSource => source != null),
  )

  const selectedStoryPhotos = computed<StoryPhoto[]>(() =>
    selectedPhotoSources.value.map((source, index) => ({
      mealEntryId: source.mealEntryId,
      photoUrl: source.photoUrl,
      orderIndex: index,
    })),
  )

  const canOpenShare = computed(() => selectedStoryPhotos.value.length > 0)

  async function hydratePhotoSources(): Promise<void> {
    loadingSources.value = true

    try {
      const sources = await storyApi.getPhotoSources(draft.value.date)
      photoSources.value = sources
      const validIds = new Set(sources.map((source) => source.mealEntryId))
      draft.value.selectedPhotoIds = draft.value.selectedPhotoIds.filter((id) => validIds.has(id))
    } finally {
      loadingSources.value = false
    }
  }

  async function setDate(date: string): Promise<void> {
    draft.value.date = date
    draft.value.selectedPhotoIds = []
    await hydratePhotoSources()
  }

  function setKind(kind: StoryKind): void {
    draft.value.kind = kind
  }

  function togglePhotoSelection(mealEntryId: number): void {
    const selected = draft.value.selectedPhotoIds
    const existingIndex = selected.indexOf(mealEntryId)

    if (existingIndex >= 0) {
      draft.value.selectedPhotoIds = selected.filter((id) => id !== mealEntryId)
      return
    }

    if (selected.length >= 3) return
    draft.value.selectedPhotoIds = [...selected, mealEntryId]
  }

  function clearSelection(): void {
    draft.value.selectedPhotoIds = []
  }

  return {
    draft,
    photoSources,
    loadingSources,
    selectedPhotoSources,
    selectedStoryPhotos,
    canOpenShare,
    setDate,
    setKind,
    togglePhotoSelection,
    clearSelection,
    hydratePhotoSources,
  }
}

export function provideStoryDraft(draftStore: UseStoryDraft): UseStoryDraft {
  provide(STORY_DRAFT_KEY, draftStore)
  return draftStore
}

export function useStoryDraft(): UseStoryDraft {
  const draftStore = inject(STORY_DRAFT_KEY)
  if (!draftStore) {
    throw new Error('Story draft state is not available outside StoryEditorPage.')
  }

  return draftStore
}
