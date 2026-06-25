<script setup lang="ts">
import { ref } from 'vue'
import { Icon } from '@/shared/design-system'
import type { RecipeIngredientInput } from '@/features/recipe/api'
import { formatQuantity, parseQuantity } from '@/features/me/parseQuantity'
import { moveItem, useSortable } from '@/shared/composables/useSortable'

const props = defineProps<{ modelValue: RecipeIngredientInput[] }>()
const emit = defineEmits<{ 'update:modelValue': [RecipeIngredientInput[]] }>()

interface Row {
  key: number
  name: string
  amount: string
  unit: string
}

let nextKey = 0
const rows = ref<Row[]>(
  props.modelValue.map((it) => ({
    key: nextKey++,
    name: it.name,
    amount: it.amount == null ? '' : String(it.amount),
    unit: it.unit ?? '',
  })),
)

const listEl = ref<HTMLElement | null>(null)
const { draggingIndex, startDrag } = useSortable({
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
        const amountText = r.amount.trim()
        const merged = formatQuantity(amountText === '' ? null : Number(amountText), r.unit.trim() || null)
        const { amount, unit } = parseQuantity(merged)
        return { name: r.name.trim(), amount, unit }
      }),
  )
}

function addRow() {
  rows.value.push({ key: nextKey++, name: '', amount: '', unit: '' })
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
      끌어서 순서 변경, 수량과 단위를 직접 수정해 보세요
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
          aria-label="재료 순서 변경"
          @pointerdown="startDrag(i, $event)"
        >
          <span aria-hidden="true">⋮⋮</span>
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
          v-model="row.amount"
          type="number"
          inputmode="decimal"
          step="any"
          placeholder="수량"
          aria-label="수량"
          class="w-20 shrink-0 rounded-[var(--radius-sm)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-2 py-1 text-right text-[length:var(--font-size-label)] text-[color:var(--color-text)] focus:border-[var(--color-brand)] focus:outline-none focus:shadow-[var(--ring-brand)]"
          @input="emitUp"
        />

        <input
          v-model="row.unit"
          type="text"
          placeholder="단위"
          aria-label="단위"
          maxlength="20"
          class="w-16 shrink-0 bg-transparent px-1 py-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)] focus:outline-none"
          @input="emitUp"
        />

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
