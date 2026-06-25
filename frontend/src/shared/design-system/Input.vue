<script setup lang="ts">
import { computed, onMounted, ref, useId } from 'vue'

type InputType = 'text' | 'email' | 'password' | 'search' | 'tel' | 'number' | 'time'
type Size = 'md' | 'lg'

const props = withDefaults(
  defineProps<{
    modelValue?: string
    label?: string
    helper?: string
    error?: string
    placeholder?: string
    type?: InputType
    size?: Size
    disabled?: boolean
    autofocus?: boolean
    autocomplete?: string
    inputmode?: 'text' | 'numeric' | 'email' | 'tel' | 'search'
  }>(),
  {
    modelValue: '',
    type: 'text',
    size: 'md',
    disabled: false,
    autofocus: false,
  },
)

const inputEl = ref<HTMLInputElement | null>(null)
onMounted(() => {
  if (props.autofocus) inputEl.value?.focus()
})

defineEmits<{ 'update:modelValue': [value: string] }>()

defineOptions({ inheritAttrs: false })

const uid = useId()
const helperId = computed(() => (props.helper ? `${uid}-helper` : undefined))
const errorId = computed(() => (props.error ? `${uid}-error` : undefined))
const describedby = computed(() => errorId.value ?? helperId.value)

const sizeClass: Record<Size, string> = {
  md: 'h-11 px-3 text-[length:var(--font-size-body)]',
  lg: 'h-13 px-4 text-[length:var(--font-size-body)]',
}
</script>

<template>
  <div class="flex flex-col gap-1">
    <label
      v-if="label"
      :for="uid"
      class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]"
    >
      {{ label }}
    </label>
    <input
      v-bind="$attrs"
      ref="inputEl"
      :id="uid"
      :value="modelValue"
      :type="type"
      :placeholder="placeholder"
      :disabled="disabled"
      :autocomplete="autocomplete"
      :inputmode="inputmode"
      :aria-invalid="error ? true : undefined"
      :aria-describedby="describedby"
      :class="[
        'w-full rounded-[var(--radius-md)] bg-[var(--color-bg-surface)]',
        'text-[color:var(--color-text)] placeholder:text-[color:var(--color-text-muted)]',
        'border transition-[color,box-shadow,border-color] duration-[var(--duration-fast)] ease-[var(--ease-standard)] motion-reduce:transition-none',
        error
          ? 'border-[var(--color-accent)] focus:shadow-[var(--ring-accent)]'
          : 'border-[var(--color-border)] focus:border-[var(--color-brand)] focus:shadow-[var(--ring-brand)]',
        'focus:outline-none',
        'disabled:opacity-50 disabled:cursor-not-allowed',
        sizeClass[size],
      ]"
      @input="$emit('update:modelValue', ($event.target as HTMLInputElement).value)"
    />
    <p
      v-if="error"
      :id="errorId"
      class="text-[length:var(--font-size-label)] text-[color:var(--color-accent-hover)]"
    >
      {{ error }}
    </p>
    <p
      v-if="helper"
      :id="helperId"
      :hidden="Boolean(error)"
      class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
    >
      {{ helper }}
    </p>
  </div>
</template>
