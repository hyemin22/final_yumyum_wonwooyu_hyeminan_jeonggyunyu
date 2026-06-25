<script setup lang="ts">
/**
 * 우하단 플로팅 FAB + 도킹 채팅 위젯 (Intercom/Crisp 스타일).
 *
 * 데스크톱(md+): 우하단 고정 카드, 백드롭·스크롤락 없음 → 본문 그대로 사용 가능.
 * 모바일(<md):   풀스크린 시트 + 백드롭 + body 스크롤락 + #app inert — 완전 모달.
 *
 * a11y:
 *  - open 시 패널 첫 포커스 = 닫기 버튼, close 시 FAB로 복귀.
 *  - ESC 닫기 (top-of-stack 방식, BottomSheet.vue 패턴 차용).
 *  - 모바일만 aria-modal="true" + scroll-lock + #app inert.
 *
 * scroll-lock: BottomSheet.vue의 모듈레벨 openCount 패턴을 자체 포함 — 이 패널과
 *              BottomSheet가 동시에 열릴 일은 레시피 상세에서 사실상 없어 충돌 없음.
 */
import { nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { Fab, Icon } from '@/shared/design-system'
import { acquireScrollLock, releaseScrollLock, pushEsc, popEsc } from '@/shared/design-system/overlayUtils'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
import ChatAssistantAvatar from './ChatAssistantAvatar.vue'
import ChatbotConversation from './ChatbotConversation.vue'

const props = defineProps<{ recipeId: number | null }>()

const { isDesktop } = useDeviceLayout()

const open = ref(false)

// --- refs ------------------------------------------------------------
const fabRef = ref<InstanceType<typeof Fab> | null>(null)
const closeBtnRef = ref<HTMLButtonElement | null>(null)

// --- focus return ----------------------------------------------------
let returnFocusTarget: Element | null = null

// --- open/close 관리 -------------------------------------------------
let myEsc: (() => void) | null = null
let mobileLockHeld = false

function setOpen(isOpen: boolean) {
  if (isOpen) {
    if (typeof document !== 'undefined') {
      returnFocusTarget = document.activeElement
    }
    // 모바일 전용 scroll-lock
    if (!isDesktop.value && !mobileLockHeld) {
      acquireScrollLock()
      mobileLockHeld = true
    }
    if (!myEsc) {
      myEsc = () => { open.value = false }
      pushEsc(myEsc)
    }
    nextTick(() => {
      closeBtnRef.value?.focus()
    })
  } else {
    if (myEsc) {
      popEsc(myEsc)
      myEsc = null
    }
    if (mobileLockHeld) {
      releaseScrollLock()
      mobileLockHeld = false
    }
    if (returnFocusTarget instanceof HTMLElement) {
      nextTick(() => {
        ;(returnFocusTarget as HTMLElement).focus()
        returnFocusTarget = null
      })
    }
  }
}

watch(open, setOpen)

// 데스크톱 전환 시 열려 있으면 scroll-lock 해제
watch(isDesktop, (desktop) => {
  if (desktop && mobileLockHeld) {
    releaseScrollLock()
    mobileLockHeld = false
  }
})

onBeforeUnmount(() => setOpen(false))
</script>

<template>
  <!-- FAB 고정 래퍼 — Fab 자체는 position:static, 래퍼가 fixed 소유(AppLayout:90 패턴) -->
  <div class="fixed bottom-4 right-4 z-[var(--z-tabbar)] md:bottom-6 md:right-6">
    <Fab
      ref="fabRef"
      variant="brand"
      size="md"
      ariaLabel="츄츄츄에게 질문하기"
      :aria-expanded="open"
      aria-haspopup="dialog"
      @click="open = !open"
    >
      <Icon
        :name="open ? 'close' : 'chat-fill'"
        class="text-[22px]"
      />
    </Fab>
  </div>

  <!-- 오버레이 패널 -->
  <Teleport to="#overlays">
    <!-- 모바일 백드롭 (데스크톱 없음) -->
    <Transition
      enter-active-class="transition-opacity duration-[var(--duration-base)] motion-reduce:transition-none"
      leave-active-class="transition-opacity duration-[var(--duration-base)] motion-reduce:transition-none"
      enter-from-class="opacity-0"
      leave-to-class="opacity-0"
    >
      <div
        v-if="open && !isDesktop"
        aria-hidden="true"
        class="fixed inset-0 z-[var(--z-modal)] bg-[var(--color-bg-overlay)]"
        @click="open = false"
      />
    </Transition>

    <!-- 패널 — 데스크톱: 우하단 카드 / 모바일: 풀스크린 시트 -->
    <Transition
      :enter-active-class="isDesktop
        ? 'transition duration-[var(--duration-base)] ease-[var(--ease-standard)] motion-reduce:transition-none'
        : 'transition-transform duration-[var(--duration-base)] ease-out motion-reduce:transition-none'"
      :leave-active-class="isDesktop
        ? 'transition duration-[var(--duration-fast)] ease-[var(--ease-standard)] motion-reduce:transition-none'
        : 'transition-transform duration-[var(--duration-fast)] ease-in motion-reduce:transition-none'"
      :enter-from-class="isDesktop ? 'opacity-0 scale-95 origin-bottom-right' : 'translate-y-full'"
      :leave-to-class="isDesktop ? 'opacity-0 scale-95 origin-bottom-right' : 'translate-y-full'"
    >
      <div
        v-if="open"
        role="dialog"
        :aria-modal="!isDesktop"
        aria-label="츄츄츄"
        :class="[
          'z-[var(--z-modal)] flex flex-col bg-[var(--color-bg-surface)]',
          isDesktop
            ? 'fixed bottom-[88px] right-6 w-[min(384px,calc(100vw-2rem))] h-[min(70vh,560px)] rounded-[var(--radius-lg)] shadow-[var(--shadow-md)]'
            : 'fixed inset-x-0 bottom-0 h-[92dvh] rounded-t-[var(--radius-lg)] shadow-[var(--shadow-md)]',
        ]"
        @click.stop
      >
        <!-- 패널 헤더 -->
        <div class="flex shrink-0 items-center gap-2.5 border-b border-[var(--color-border-soft)] px-4 py-3">
          <ChatAssistantAvatar size="sm" />
          <span class="flex-1 text-[length:var(--font-size-h2)] font-bold text-[color:var(--color-text)]">
            츄츄츄
          </span>
          <button
            ref="closeBtnRef"
            type="button"
            aria-label="닫기"
            class="rounded-full p-1.5 text-[color:var(--color-text-soft)] transition-colors duration-[var(--duration-fast)] hover:bg-[var(--color-bg-muted)] focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]"
            @click="open = false"
          >
            <Icon name="close" class="text-[18px]" />
          </button>
        </div>

        <!-- 챗 본체 — flex-1로 남은 높이 채움 -->
        <div class="min-h-0 flex-1">
          <ChatbotConversation :recipe-id="recipeId" />
        </div>
      </div>
    </Transition>
  </Teleport>
</template>
