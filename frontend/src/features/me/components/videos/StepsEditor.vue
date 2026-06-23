<script setup lang="ts">
/**
 * 조리 단계 편집기 (importEditStep / 웹 수정 허브 인라인 공용).
 * 행: ☰ 드래그 · 단계번호 · 설명 텍스트 · ↑↓ · ✕ · "＋ 조리 단계 추가".
 * 단계 번호는 배열 순서로 자동(표시 전용). 빈 텍스트 행은 페이로드 제외(BE @NotBlank).
 * v-model = RecipeStepInput[]; 마운트 후 내부 rows 가 SoT.
 */
import { ref } from 'vue'
import { Icon } from '@/shared/design-system'
import type { RecipeStepInput } from '@/features/recipe/api'
import { useSortable, moveItem } from '@/shared/composables/useSortable'

const props = defineProps<{ modelValue: RecipeStepInput[] }>()
const emit = defineEmits<{ 'update:modelValue': [RecipeStepInput[]] }>()

interface Row {
  key: number
  text: string
}

let nextKey = 0
const rows = ref<Row[]>(props.modelValue.map((it) => ({ key: nextKey++, text: it.text })))

const listEl = ref<HTMLElement | null>(null)
const { draggingIndex, startDrag, moveUp, moveDown, canMoveUp, canMoveDown } = useSortable({
  container: listEl,
  count: () => rows.value.length,
  move: (from, to) => {
    moveItem(rows.value, from, to)
    emitUp()
  },
})

function emitUp() {
  emit(
    'update:modelValue',
    rows.value.filter((r) => r.text.trim() !== '').map((r) => ({ text: r.text.trim() })),
  )
}

function addRow() {
  rows.value.push({ key: nextKey++, text: '' })
  emitUp()
}
function removeRow(index: number) {
  rows.value.splice(index, 1)
  emitUp()
}
</script>

<template>
  <div class="flex flex-col gap-3">
    <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
      끌어서 순서 변경 · 텍스트 탭해 수정
    </p>

    <ul ref="listEl" class="flex flex-col gap-2">
      <li
        v-for="(row, i) in rows"
        :key="row.key"
        data-sortable-item
        class="flex items-start gap-2 rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] p-2.5"
        :class="draggingIndex === i ? 'bg-[var(--color-brand-tint)] shadow-[var(--shadow-sm)]' : ''"
      >
        <button
          type="button"
          class="mt-1 shrink-0 cursor-grab touch-none px-1 text-[color:var(--color-text-muted)] active:cursor-grabbing"
          aria-label="끌어서 순서 변경"
          @pointerdown="startDrag(i, $event)"
        >
          <span aria-hidden="true">☰</span>
        </button>

        <span
          aria-hidden="true"
          class="mt-0.5 grid size-6 shrink-0 place-items-center rounded-full bg-[var(--color-accent-tint)] text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-accent)]"
        >
          {{ i + 1 }}
        </span>

        <textarea
          v-model="row.text"
          rows="2"
          :aria-label="`${i + 1}단계 설명`"
          placeholder="조리 단계 설명"
          class="min-w-0 flex-1 resize-none rounded-[var(--radius-sm)] bg-transparent py-0.5 text-[length:var(--font-size-body)] text-[color:var(--color-text)] placeholder:text-[color:var(--color-text-muted)] focus:outline-none"
          @input="emitUp"
        />

        <div class="mt-0.5 flex shrink-0 flex-col">
          <button
            type="button"
            :disabled="!canMoveUp(i)"
            aria-label="위로 이동"
            class="px-1 text-[10px] leading-none text-[color:var(--color-text-soft)] disabled:opacity-30"
            @click="moveUp(i)"
          >
            ▲
          </button>
          <button
            type="button"
            :disabled="!canMoveDown(i)"
            aria-label="아래로 이동"
            class="px-1 text-[10px] leading-none text-[color:var(--color-text-soft)] disabled:opacity-30"
            @click="moveDown(i)"
          >
            ▼
          </button>
        </div>

        <button
          type="button"
          aria-label="단계 삭제"
          class="mt-1 shrink-0 px-1 text-red-500"
          @click="removeRow(i)"
        >
          ✕
        </button>
      </li>
    </ul>

    <button
      type="button"
      class="w-full rounded-[var(--radius-md)] border border-dashed border-[var(--color-border)] py-2.5 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-brand-deep)]"
      @click="addRow"
    >
      <Icon name="plus" /> 조리 단계 추가
    </button>
  </div>
</template>
