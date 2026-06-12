<script setup lang="ts">
import { Card } from '@/shared/design-system'
import type { RecipeChapter } from '../../api'

/** 챕터 리스트 — 클릭 시 영상이 해당 시점부터 재생되도록 부모에 seek 위임. */
defineProps<{
  chapters: RecipeChapter[] | null
  error: boolean
}>()

defineEmits<{ seek: [startSec: number] }>()

function timestamp(sec: number) {
  return `${Math.floor(sec / 60)}:${String(sec % 60).padStart(2, '0')}`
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
    <p
      v-else-if="!chapters.length"
      class="py-8 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]"
    >
      아직 챕터가 준비되지 않았어요.
    </p>
    <ol v-else class="flex flex-col gap-2">
      <li v-for="chapter in chapters" :key="chapter.id">
        <Card
          as="button"
          variant="surface"
          radius="md"
          interactive
          class="flex w-full items-center gap-3 p-3 text-left"
          @click="$emit('seek', chapter.start_sec)"
        >
          <span
            class="shrink-0 rounded-[var(--radius-xs)] bg-[var(--color-brand-tint)] px-2 py-1 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-brand-deep)]"
          >
            {{ timestamp(chapter.start_sec) }}
          </span>
          <span class="flex-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]">
            {{ chapter.title ?? `챕터 ${chapter.order_idx}` }}
          </span>
          <span aria-hidden="true" class="text-[color:var(--color-text-muted)]">▶</span>
        </Card>
      </li>
    </ol>
  </div>
</template>
