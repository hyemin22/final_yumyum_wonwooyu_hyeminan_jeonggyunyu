<script setup lang="ts">
/**
 * 재료 편집기 (importEditIng / 웹 수정 허브 인라인 공용).
 * 행: ☰ 드래그 · 이름 · 수량(단일 자유 텍스트) · ↑↓ · ✕ · "＋ 재료 추가".
 * 수량은 저장 시 parseQuantity 로 { amount, unit } 분리. 빈 이름 행은 페이로드에서 제외(BE @NotBlank).
 * v-model = RecipeIngredientInput[]; 마운트 후 내부 rows 가 SoT.
 */
import { ref } from 'vue'
import { Icon } from '@/shared/design-system'
import type { RecipeIngredientInput } from '@/features/recipe/api'
import { parseQuantity, formatQuantity } from '@/features/me/parseQuantity'
import { useSortable, moveItem } from '@/shared/composables/useSortable'

const props = defineProps<{ modelValue: RecipeIngredientInput[] }>()
const emit = defineEmits<{ 'update:modelValue': [RecipeIngredientInput[]] }>()

interface Row {
  key: number
  name: string
  quantity: string
}

let nextKey = 0
const rows = ref<Row[]>(
  props.modelValue.map((it) => ({
    key: nextKey++,
    name: it.name,
    quantity: formatQuantity(it.amount ?? null, it.unit ?? null),
  })),
)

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
    rows.value
      .filter((r) => r.name.trim() !== '')
      .map((r) => {
        const { amount, unit } = parseQuantity(r.quantity)
        return { name: r.name.trim(), amount, unit }
      }),
  )
}

function addRow() {
  rows.value.push({ key: nextKey++, name: '', quantity: '' })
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
      끌어서 순서 변경 · 수량 필드 탭해 수정
    </p>

    <ul
      ref="listEl"
      class="overflow-hidden rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-[var(--color-bg-surface)]"
    >
      <li
        v-for="(row, i) in rows"
        :key="row.key"
        data-sortable-item
        class="flex items-center gap-2 px-3 py-2.5"
        :class="[
          i > 0 ? 'border-t border-[var(--color-border-soft)]' : '',
          draggingIndex === i ? 'bg-[var(--color-brand-tint)] shadow-[var(--shadow-sm)]' : '',
        ]"
      >
        <button
          type="button"
          class="shrink-0 cursor-grab touch-none px-1 text-[color:var(--color-text-muted)] active:cursor-grabbing"
          aria-label="끌어서 순서 변경"
          @pointerdown="startDrag(i, $event)"
        >
          <span aria-hidden="true">☰</span>
        </button>

        <input
          v-model="row.name"
          type="text"
          placeholder="재료명"
          aria-label="재료명"
          maxlength="100"
          class="min-w-0 flex-1 bg-transparent text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)] placeholder:text-[color:var(--color-text-muted)] focus:outline-none"
          @input="emitUp"
        />

        <input
          v-model="row.quantity"
          type="text"
          placeholder="수량"
          aria-label="수량"
          maxlength="24"
          class="w-20 shrink-0 rounded-[var(--radius-sm)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-2 py-1 text-right text-[length:var(--font-size-label)] text-[color:var(--color-text)] focus:border-[var(--color-brand)] focus:outline-none focus:shadow-[var(--ring-brand)]"
          @input="emitUp"
        />

        <div class="flex shrink-0 flex-col">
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
          aria-label="재료 삭제"
          class="shrink-0 px-1 text-red-500"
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
      <Icon name="plus" /> 재료 추가
    </button>
  </div>
</template>
