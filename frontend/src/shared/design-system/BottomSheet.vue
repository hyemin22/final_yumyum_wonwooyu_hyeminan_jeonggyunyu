<script setup lang="ts">
import { onBeforeUnmount, watch } from 'vue'

type Size = 'sm' | 'md' | 'full'

const props = withDefaults(
  defineProps<{
    open: boolean
    title?: string
    size?: Size
    closeOnBackdrop?: boolean
    closeOnEsc?: boolean
  }>(),
  {
    size: 'md',
    closeOnBackdrop: true,
    closeOnEsc: true,
  },
)

const emit = defineEmits<{ close: [] }>()

const sizeClass: Record<Size, string> = {
  sm: 'max-h-[40vh]',
  md: 'max-h-[70vh]',
  full: 'max-h-[92vh]',
}

// Module-level state shared across all instances — nested sheets stay correct.
let openCount = 0
let prevBodyOverflow: string | null = null
const escStack: Array<() => void> = []

function acquireScrollLock() {
  if (typeof document === 'undefined') return
  if (openCount === 0) {
    prevBodyOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
  }
  openCount += 1
}

function releaseScrollLock() {
  if (typeof document === 'undefined') return
  if (openCount === 0) return
  openCount -= 1
  if (openCount === 0) {
    document.body.style.overflow = prevBodyOverflow ?? ''
    prevBodyOverflow = null
  }
}

function topEscHandler(e: KeyboardEvent) {
  if (e.key !== 'Escape') return
  const top = escStack[escStack.length - 1]
  if (!top) return
  e.stopPropagation()
  top()
}

function pushEsc(handler: () => void) {
  if (typeof document === 'undefined') return
  if (escStack.length === 0) document.addEventListener('keydown', topEscHandler)
  escStack.push(handler)
}

function popEsc(handler: () => void) {
  if (typeof document === 'undefined') return
  const i = escStack.lastIndexOf(handler)
  if (i >= 0) escStack.splice(i, 1)
  if (escStack.length === 0) document.removeEventListener('keydown', topEscHandler)
}

let myEsc: (() => void) | null = null
let lockHeld = false

function setOpen(isOpen: boolean) {
  if (isOpen) {
    if (!lockHeld) {
      acquireScrollLock()
      lockHeld = true
    }
    if (props.closeOnEsc && !myEsc) {
      myEsc = () => emit('close')
      pushEsc(myEsc)
    }
  } else {
    if (myEsc) {
      popEsc(myEsc)
      myEsc = null
    }
    if (lockHeld) {
      releaseScrollLock()
      lockHeld = false
    }
  }
}

// `immediate: true` ensures lock applies when the sheet mounts already open
// (e.g. Pinia persist hydrated state).
watch(() => props.open, setOpen, { immediate: true })

// Guarantees release on unmount-during-transition.
onBeforeUnmount(() => setOpen(false))
</script>

<template>
  <Teleport to="body">
    <Transition
      enter-active-class="transition-opacity duration-200"
      leave-active-class="transition-opacity duration-200"
      enter-from-class="opacity-0"
      leave-to-class="opacity-0"
    >
      <!-- backdrop: 장식용 스크림(포인터 전용 닫기 경로) — 키보드 닫기는 ESC 스택이 담당.
           스크린리더에서 숨겨 click-events-have-key-events 류 상호작용 룰 대상에서 제외 -->
      <div
        v-if="open"
        aria-hidden="true"
        class="fixed inset-0 z-[var(--z-modal)] bg-[var(--color-bg-overlay)]"
        @click="closeOnBackdrop && emit('close')"
      />
    </Transition>

    <Transition
      enter-active-class="transition-transform duration-200 ease-out"
      leave-active-class="transition-transform duration-150 ease-in"
      enter-from-class="translate-y-full"
      leave-to-class="translate-y-full"
    >
      <div
        v-if="open"
        role="dialog"
        aria-modal="true"
        :aria-label="title"
        :class="[
          'fixed inset-x-0 bottom-0 z-[var(--z-modal)] flex flex-col rounded-t-[var(--radius-lg)] bg-[var(--color-bg-surface)] shadow-[var(--shadow-md)]',
          sizeClass[size],
        ]"
        @click.stop
      >
        <div
          aria-hidden="true"
          class="mx-auto my-2 h-1.5 w-10 rounded-full bg-[var(--color-bg-muted)]"
        />
        <header v-if="title || $slots.header" class="px-5 pb-2">
          <slot name="header">
            <h2 class="text-[length:var(--font-size-h2)] font-bold text-[color:var(--color-text)]">
              {{ title }}
            </h2>
          </slot>
        </header>
        <div class="flex-1 overflow-y-auto px-5 pb-6">
          <slot />
        </div>
      </div>
    </Transition>
  </Teleport>
</template>
