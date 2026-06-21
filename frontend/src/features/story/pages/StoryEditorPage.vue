<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterView, useRouter } from 'vue-router'
import { Button, Card } from '@/shared/design-system'
import StoryCanvas from '../components/StoryCanvas.vue'
import { createStoryDraft, provideStoryDraft } from '../composables/useStoryDraft'

const router = useRouter()
const draftStore = provideStoryDraft(createStoryDraft())
const shareBlob = ref<Blob | null>(null)
const renderError = ref<string | null>(null)

const selectedCountLabel = computed(() => `${draftStore.selectedStoryPhotos.value.length}/3`)
const totalKcal = computed(() =>
  draftStore.selectedPhotoSources.value.reduce((sum, source) => sum + (source.nutrition.kcal ?? 0), 0),
)

function handleRendered(payload: { blob: Blob }) {
  shareBlob.value = payload.blob
  renderError.value = null
}

function handleRenderError(error: Error) {
  shareBlob.value = null
  renderError.value = error.message
}

function openPhotoPicker() {
  void router.push({ name: 'story-photo-picker' })
}

function openShareDraft() {
  if (!draftStore.canOpenShare.value || !shareBlob.value) return
  void router.push({ name: 'story-draft-share' })
}

onMounted(() => {
  void draftStore.hydratePhotoSources()
})
</script>

<template>
  <div class="mx-auto flex min-h-[calc(100dvh-56px)] w-full max-w-6xl flex-col gap-6 px-4 py-5 md:px-6">
    <div class="grid gap-6 md:grid-cols-[minmax(0,420px)_minmax(0,1fr)] md:items-start">
      <section class="space-y-4">
        <div class="space-y-1">
          <p class="text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-brand-deep)]">
            STORY MAKER
          </p>
          <h1 class="text-[length:var(--font-size-h1)] font-bold text-[color:var(--color-text)]">
            오늘 스토리를 미리 보고 공유 흐름을 이어가세요.
          </h1>
        </div>

        <StoryCanvas
          v-if="draftStore.selectedStoryPhotos.value.length > 0"
          :photos="draftStore.selectedStoryPhotos.value"
          :date-label="draftStore.draft.value.date"
          :total-kcal="totalKcal"
          carb-label="CARB"
          protein-label="PROTEIN"
          fat-label="FAT"
          @rendered="handleRendered"
          @error="handleRenderError"
        />

        <Card v-else variant="muted" radius="lg" class="flex min-h-[320px] items-center justify-center p-6">
          <p class="text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
            먼저 끼니 사진을 선택하면 9:16 스토리 미리보기가 여기 표시됩니다.
          </p>
        </Card>

        <p v-if="renderError" class="text-[length:var(--font-size-caption)] text-red-500">
          {{ renderError }}
        </p>
      </section>

      <section class="space-y-4">
        <Card radius="lg" class="space-y-4 p-5">
          <div class="flex items-center justify-between gap-3">
            <div>
              <h2 class="text-[length:var(--font-size-h2)] font-bold text-[color:var(--color-text)]">
                제작 설정
              </h2>
              <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                날짜와 사진 선택 순서를 유지한 채 하위 화면으로 이동합니다.
              </p>
            </div>
            <span class="rounded-[var(--radius-pill)] bg-[var(--color-brand-tint)] px-3 py-1 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-brand-deep)]">
              {{ selectedCountLabel }}
            </span>
          </div>

          <label class="flex flex-col gap-2">
            <span class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]">
              날짜
            </span>
            <input
              :value="draftStore.draft.value.date"
              type="date"
              class="h-11 rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3"
              @change="draftStore.setDate(($event.target as HTMLInputElement).value)"
            />
          </label>

          <div class="grid grid-cols-2 gap-3">
            <Button
              :variant="draftStore.draft.value.kind === 'today' ? 'primary' : 'secondary'"
              @click="draftStore.setKind('today')"
            >
              오늘
            </Button>
            <Button
              :variant="draftStore.draft.value.kind === 'weekly' ? 'primary' : 'secondary'"
              @click="draftStore.setKind('weekly')"
            >
              주간
            </Button>
          </div>

          <div class="grid gap-3 md:grid-cols-2">
            <Button size="lg" @click="openPhotoPicker">사진 선택</Button>
            <Button
              variant="secondary"
              size="lg"
              :disabled="!draftStore.canOpenShare.value || !shareBlob"
              @click="openShareDraft"
            >
              미리보기 공유
            </Button>
          </div>
        </Card>

        <RouterView v-slot="{ Component }">
          <Transition
            enter-active-class="transition duration-200 ease-out"
            enter-from-class="translate-y-2 opacity-0"
            leave-active-class="transition duration-150 ease-in"
            leave-to-class="translate-y-1 opacity-0"
            mode="out-in"
          >
            <component :is="Component" />
          </Transition>
        </RouterView>
      </section>
    </div>
  </div>
</template>
