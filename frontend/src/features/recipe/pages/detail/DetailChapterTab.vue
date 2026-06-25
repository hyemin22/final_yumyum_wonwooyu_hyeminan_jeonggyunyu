<script setup lang="ts">
import { Card } from '@/shared/design-system'
import type { RecipeChapter, RecipeStep } from '../../api'

/** 챕터 리스트 — 클릭 시 영상이 해당 시점부터 재생되도록 부모에 seek 위임. */
const props = defineProps<{
  chapters: RecipeChapter[] | null
  error: boolean
  /** 현재 재생 위치(부모 startSec). 이 구간에 들어가는 챕터를 ▶재생중으로 강조. */
  currentStartSec: number
  /** 챕터가 없는 경우 대체 표시할 조리 단계 리스트 */
  fallbackSteps?: RecipeStep[]
}>()

defineEmits<{ seek: [startSec: number] }>()

function timestamp(sec: number) {
  return `${Math.floor(sec / 60)}:${String(sec % 60).padStart(2, '0')}`
}

function isPlaying(chapter: RecipeChapter) {
  return chapter.start_sec <= props.currentStartSec && props.currentStartSec < chapter.end_sec
}
</script>

<template>
  <div aria-live="polite">
    <p
      v-if="error"
      class="py-8 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]"
    >
      챕터를 불러오지 못했습니다.
    </p>
    <p
      v-else-if="chapters === null"
      class="py-8 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
    >
      불러오는 중…
    </p>
    <template v-else-if="chapters.length > 0">
      <p class="mb-3 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
        챕터를 탭하면 위 영상이 해당 구간으로 이동해요
      </p>
      <ol class="flex flex-col gap-2">
        <li v-for="chapter in chapters" :key="chapter.id">
          <Card
            as="button"
            :variant="isPlaying(chapter) ? 'accent-tint' : 'surface'"
            radius="md"
            interactive
            class="flex w-full items-center gap-3 p-3 text-left"
            :class="{ 'ring-1 ring-[var(--color-accent)]': isPlaying(chapter) }"
            @click="$emit('seek', chapter.start_sec)"
          >
            <div
              class="relative aspect-video w-24 shrink-0 overflow-hidden rounded-[var(--radius-xs)] bg-[var(--color-bg-muted)]"
            >
              <img
                v-if="chapter.thumbnail_url"
                :src="chapter.thumbnail_url"
                alt=""
                loading="lazy"
                class="absolute inset-0 size-full object-cover"
              />
              <span
                v-else
                aria-hidden="true"
                class="absolute inset-0 grid place-items-center text-[length:var(--font-size-body)]"
              >
                🍳
              </span>
              <span
                class="absolute right-1 bottom-1 rounded-[var(--radius-xs)] bg-[var(--color-bg-overlay)] px-1 py-0.5 text-[length:var(--font-size-caption)] font-semibold text-white"
              >
                {{ timestamp(chapter.start_sec) }}
              </span>
            </div>
            <div class="flex min-w-0 flex-1 flex-col gap-0.5">
              <span
                class="text-[length:var(--font-size-label)] font-semibold"
                :class="
                  isPlaying(chapter)
                    ? 'text-[color:var(--color-accent)]'
                    : 'text-[color:var(--color-text)]'
                "
              >
                {{ chapter.title ? `${chapter.order_idx}. ${chapter.title}` : `챕터 ${chapter.order_idx}` }}
              </span>
              <span
                v-if="isPlaying(chapter)"
                class="text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-accent)]"
              >
                ▶ 재생중
              </span>
            </div>
          </Card>
        </li>
      </ol>
    </template>
    <template v-else-if="fallbackSteps && fallbackSteps.length > 0">
      <p class="mb-3 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
        이 영상은 아직 타임라인(챕터)을 제공하지 않아 조리 단계로 대체합니다.
      </p>
      <ol class="flex flex-col gap-2">
        <li v-for="step in fallbackSteps" :key="step.id">
          <Card
            variant="surface"
            radius="md"
            class="flex w-full items-start gap-3 p-3 text-left"
          >
            <div
              class="relative grid aspect-square w-10 shrink-0 place-items-center overflow-hidden rounded-[var(--radius-xs)] bg-[var(--color-bg-muted)] font-bold text-[color:var(--color-text-soft)]"
            >
              {{ step.order_idx }}
            </div>
            <div class="flex min-w-0 flex-1 flex-col gap-0.5 pt-2 text-[length:var(--font-size-body)]">
              <span class="text-[color:var(--color-text)] whitespace-pre-wrap leading-tight">
                {{ step.text }}
              </span>
            </div>
          </Card>
        </li>
      </ol>
    </template>
    <p
      v-else
      class="py-8 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]"
    >
      아직 챕터나 조리 단계가 준비되지 않았어요.
    </p>
  </div>
</template>
